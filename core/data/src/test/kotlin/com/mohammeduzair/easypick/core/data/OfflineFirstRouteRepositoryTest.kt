package com.mohammeduzair.easypick.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.mockapi.Endpoint
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.testing.testRoute
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.milliseconds

@RunWith(AndroidJUnit4::class)
class OfflineFirstRouteRepositoryTest {
    private var fixture = DataFixture()
    private val routes get() = fixture.routes

    @After
    fun close() = fixture.close()

    private suspend fun stored() = routes.route(ROUTE).first()

    @Test
    fun `the list is empty first and then shows what a refresh stored`() =
        runTest {
            fixture.api.setRoutes(listOf(testRoute(ROUTE)))

            routes.routes.test {
                assertThat(awaitItem()).isEmpty()
                assertThat(routes.refreshRoutes()).isEqualTo(Outcome.Success(Unit))
                assertThat(awaitItem()).containsExactly(testRoute(ROUTE))
            }
        }

    @Test
    fun `a failed refresh keeps the stored routes and reports the error`() =
        runTest {
            fixture.givenStored()
            fixture.api.offline = true

            assertThat(routes.refreshRoutes()).isEqualTo(Outcome.Failure(AppError.Offline))
            fixture.api.offline = false

            assertThat(routes.routes.first()).containsExactly(testRoute(ROUTE))
        }

    @Test
    fun `an empty route list from the server clears the stored routes`() =
        runTest {
            fixture.givenStored()
            fixture.api.setRoutes(emptyList())

            routes.refreshRoutes()

            assertThat(routes.routes.first()).isEmpty()
        }

    @Test
    fun `the sales date reaches the server call unchanged and null sends today`() =
        runTest {
            fixture.api.depots = setOf("101", "202")
            routes.refreshRoutes()
            val date = LocalDate.parse("2026-01-05")
            fixture.source.emit(AppSettings(depotCode = "202", salesDate = date))

            routes.refreshRoutes()

            assertThat(fixture.api.calls.map { it.asked() })
                .containsExactly(
                    Triple(Endpoint.ROUTES, "101", TODAY.toString()),
                    Triple(Endpoint.ROUTES, "202", date.toString()),
                ).inOrder()
        }

    @Test
    fun `no request is made before the settings are read`() =
        runTest(timeout = kotlin.time.Duration.parse("30s")) {
            val waiting = DataFixture(settings = null)
            waiting.api.depots = setOf("303")
            val refresh = async { waiting.routes.refreshRoutes() }
            runCurrent()
            assertThat(waiting.api.calls).isEmpty()

            waiting.source.emit(AppSettings(depotCode = "303"))
            refresh.await()

            assertThat(waiting.api.calls.map { it.asked() })
                .containsExactly(Triple(Endpoint.ROUTES, "303", TODAY.toString()))
            waiting.close()
        }

    @Test
    fun `the route group of the settings filters the list and not the request`() =
        runTest {
            val bakery = testRoute(140, groups = setOf(ProductGroup.BAKERY))
            val dairy = testRoute(141, groups = setOf(ProductGroup.DAIRY, ProductGroup.NON_IPNC))
            fixture.source.emit(AppSettings(routeGroup = ProductGroup.NON_IPNC))
            fixture.api.setRoutes(listOf(bakery, dairy))

            routes.refreshRoutes()

            assertThat(
                fixture.api.calls
                    .single()
                    .query,
            ).doesNotContainKey("group")
            assertThat(routes.routes.first()).containsExactly(dairy)
            fixture.source.emit(AppSettings())
            assertThat(routes.routes.first()).containsExactly(bakery, dairy).inOrder()
        }

    @Test
    fun `a refresh for a new sales date forgets what was done on the old one`() =
        runTest {
            fixture.givenStored()
            routes.claim(ROUTE)
            fixture.source.emit(AppSettings(salesDate = TODAY.plus(1, DateTimeUnit.DAY)))
            // The mock holds one set of routes for all dates; on the new date the route is free.
            fixture.api.setRoutes(listOf(testRoute(ROUTE)))

            routes.refreshRoutes()

            assertThat(stored()?.status).isEqualTo(RouteStatus.NOT_SERVED)
        }

    @Test
    fun `refreshed statuses are shown except for a route that waits to be sent`() =
        runTest {
            fixture.api.setRoutes(listOf(testRoute(ROUTE), testRoute(141)))
            routes.refreshRoutes()
            fixture.picking.savePick(ROUTE, 1001, Quantity(1, 0))
            fixture.picking.submit(ROUTE)
            fixture.api.setRoutes(listOf(ROUTE, 141).map { testRoute(it, status = RouteStatus.SERVED) })

            assertThat(routes.refreshStatuses()).isEqualTo(Outcome.Success(Unit))

            assertThat(routes.routes.first().map { it.status })
                .containsExactly(RouteStatus.NOT_SERVED, RouteStatus.SERVED)
                .inOrder()
        }

    @Test
    fun `a claim shows the route as served by this device`() =
        runTest {
            fixture.givenStored()

            assertThat(routes.claim(ROUTE)).isEqualTo(Outcome.Success(Unit))

            assertThat(stored()?.status).isEqualTo(RouteStatus.SERVING)
            assertThat(stored()?.lock).isEqualTo(RouteLock.HELD_BY_ME)
        }

    @Test
    fun `a route shown as held by someone else is claimed when the server says it is free`() =
        runTest {
            fixture.givenStored(testRoute(ROUTE, lock = RouteLock.HELD_BY_OTHER))
            fixture.api.setRoutes(listOf(testRoute(ROUTE)))

            assertThat(routes.claim(ROUTE)).isEqualTo(Outcome.Success(Unit))

            assertThat(stored()?.lock).isEqualTo(RouteLock.HELD_BY_ME)
        }

    @Test
    fun `a route held by someone else does not open without a connection`() =
        runTest {
            fixture.givenStored(testRoute(ROUTE, lock = RouteLock.HELD_BY_OTHER))
            fixture.api.offline = true

            assertThat(routes.claim(ROUTE)).isEqualTo(Outcome.Failure(AppError.Offline))
            assertThat(stored()?.lock).isEqualTo(RouteLock.HELD_BY_OTHER)
        }

    @Test
    fun `a claimed route with stored products opens without a connection`() =
        runTest {
            fixture.close()
            fixture = DataFixture(readTimeout = 200.milliseconds)
            fixture.givenStored()
            routes.claim(ROUTE)

            fixture.api.offline = true
            assertThat(routes.claim(ROUTE)).isEqualTo(Outcome.Success(Unit))

            fixture.api.offline = false
            fixture.neverAnswer(Endpoint.LOCK)
            assertThat(routes.claim(ROUTE)).isEqualTo(Outcome.Success(Unit))
        }

    @Test
    fun `an unclaimed route does not open without a connection`() =
        runTest {
            fixture.givenStored()
            fixture.api.offline = true

            assertThat(routes.claim(ROUTE)).isEqualTo(Outcome.Failure(AppError.Offline))
            assertThat(stored()?.lock).isEqualTo(RouteLock.FREE)
        }

    @Test
    fun `a claimed route without products does not open without a connection`() =
        runTest {
            fixture.givenStored(products = emptyList())
            routes.claim(ROUTE)
            fixture.api.offline = true

            assertThat(routes.claim(ROUTE)).isEqualTo(Outcome.Failure(AppError.Offline))
        }

    @Test
    fun `a refused claim refreshes the statuses`() =
        runTest {
            fixture.givenStored()
            val refused = Outcome.Failure(AppError.Api(ApiErrorCode.ROUTE_LOCKED))
            fixture.api.refuseNext(Endpoint.LOCK, 409, ApiErrorCode.ROUTE_LOCKED.name)
            fixture.api.setRoutes(
                listOf(testRoute(ROUTE, status = RouteStatus.SERVING, lock = RouteLock.HELD_BY_OTHER)),
            )

            assertThat(routes.claim(ROUTE)).isEqualTo(refused)

            assertThat(stored()?.lock).isEqualTo(RouteLock.HELD_BY_OTHER)
        }

    @Test
    fun `discard cancels the work, drops the picks, restores the route and frees the lock`() =
        runTest {
            fixture.givenStored()
            routes.claim(ROUTE)
            fixture.picking.savePick(ROUTE, 1001, Quantity(1, 0))
            fixture.picking.submit(ROUTE)
            fixture.api.clearCalls()
            fixture.scheduler.onCancel = {
                assertThat(fixture.api.calls.map { it.endpoint }).doesNotContain(Endpoint.UNLOCK)
            }

            assertThat(routes.discard(ROUTE)).isEqualTo(Outcome.Success(Unit))

            assertThat(fixture.scheduler.cancelled).containsExactly(ROUTE)
            assertThat(fixture.api.calls.map { it.endpoint }).containsExactly(Endpoint.UNLOCK)
            assertThat(fixture.scheduler.releases).isEmpty()
            assertThat(stored()?.status).isEqualTo(RouteStatus.NOT_SERVED)
            assertThat(stored()?.lock).isEqualTo(RouteLock.FREE)
            assertThat(
                fixture.picking
                    .products(ROUTE)
                    .first()
                    .mapNotNull { it.pick },
            ).isEmpty()
            assertThat(fixture.picking.pendingSubmissions.first()).isEmpty()
        }

    @Test
    fun `discarding offline does not crash and reports that the lock stays`() =
        runTest {
            fixture.givenStored()
            routes.claim(ROUTE)
            fixture.picking.savePick(ROUTE, 1001, Quantity(1, 0))
            fixture.api.offline = true

            assertThat(routes.discard(ROUTE)).isEqualTo(Outcome.Failure(AppError.Offline))

            assertThat(stored()?.lock).isEqualTo(RouteLock.FREE)
            assertThat(
                fixture.picking
                    .products(ROUTE)
                    .first()
                    .mapNotNull { it.pick },
            ).isEmpty()
        }

    private suspend fun givenReleaseWaiting() {
        fixture.givenStored()
        routes.claim(ROUTE)
        fixture.api.offline = true
        routes.discard(ROUTE)
        fixture.api.offline = false
    }

    @Test
    fun `claiming the route again cancels the waiting release before the lock request`() =
        runTest {
            givenReleaseWaiting()
            var waiting = emptySet<Pair<WorkDay, Int>>()
            fixture.api.onCall(Endpoint.LOCK) { waiting = fixture.scheduler.releases.toSet() }

            assertThat(routes.claim(ROUTE)).isEqualTo(Outcome.Success(Unit))

            assertThat(waiting).isEmpty()
            assertThat(fixture.scheduler.releases).isEmpty()
        }

    @Test
    fun `a claim sends no lock request until a running release is answered`() =
        runTest {
            givenReleaseWaiting()
            fixture.api.clearCalls()
            val asked = CountDownLatch(1)
            val answer = CountDownLatch(1)
            fixture.api.onCall(Endpoint.UNLOCK) {
                asked.countDown()
                answer.await()
            }
            val release = async(UnconfinedTestDispatcher(testScheduler)) { fixture.releaseWorker().doWork() }
            assertThat(asked.await(5, TimeUnit.SECONDS)).isTrue()

            val claim = async(UnconfinedTestDispatcher(testScheduler)) { routes.claim(ROUTE) }
            // It has not even cancelled the release, so it can't have sent the lock request.
            assertThat(fixture.scheduler.releases).containsExactly(WORK_DAY to ROUTE)
            assertThat(fixture.api.calls.map { it.endpoint }).containsExactly(Endpoint.UNLOCK)
            answer.countDown()

            assertThat(release.await()).isEqualTo(ListenableWorker.Result.success())
            assertThat(claim.await()).isEqualTo(Outcome.Success(Unit))
            assertThat(fixture.api.calls.map { it.endpoint })
                .containsExactly(Endpoint.UNLOCK, Endpoint.LOCK)
                .inOrder()
        }

    @Test
    fun `a discard schedules the release before its request and keeps the work from sending meanwhile`() =
        runTest {
            fixture.givenStored()
            routes.claim(ROUTE)
            var waiting = emptySet<Pair<WorkDay, Int>>()
            var isHeld = false
            fixture.api.onCall(Endpoint.UNLOCK) {
                waiting = fixture.scheduler.releases.toSet()
                isHeld = fixture.guard.routeLocks.isLocked
            }

            routes.discard(ROUTE)

            assertThat(waiting).containsExactly(WORK_DAY to ROUTE)
            assertThat(isHeld).isTrue()
        }

    @Test
    fun `a claim that fails leaves the release waiting`() =
        runTest {
            givenReleaseWaiting()
            fixture.api.offline = true

            assertThat(routes.claim(ROUTE)).isEqualTo(Outcome.Failure(AppError.Offline))

            assertThat(fixture.scheduler.releases).containsExactly(WORK_DAY to ROUTE)
        }

    @Test
    fun `a release the server refuses on discard is not repeated`() =
        runTest {
            fixture.givenStored()
            routes.claim(ROUTE)
            fixture.api.refuseNext(Endpoint.UNLOCK, 409, ApiErrorCode.ROUTE_LOCKED.name)

            routes.discard(ROUTE)

            assertThat(fixture.scheduler.releases).isEmpty()
        }
}
