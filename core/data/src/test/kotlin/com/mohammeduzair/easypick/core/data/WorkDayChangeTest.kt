package com.mohammeduzair.easypick.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.WorkDayResult
import com.mohammeduzair.easypick.core.mockapi.Endpoint
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.testing.testPick
import com.mohammeduzair.easypick.core.testing.testProduct
import com.mohammeduzair.easypick.core.testing.testRoute
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

/** A change of the work day while other calls are still running. */
@RunWith(AndroidJUnit4::class)
class WorkDayChangeTest {
    private val fixture = DataFixture()
    private val routes = fixture.routes
    private val picking = fixture.picking
    private val tomorrow = TODAY.plus(1, DateTimeUnit.DAY)
    private val notFound = Outcome.Failure(AppError.Api(ApiErrorCode.ROUTE_NOT_FOUND))

    @After
    fun close() = fixture.close()

    private suspend fun changeDay() {
        fixture.settingsRepository.setWorkDay("101", tomorrow, discardPicks = true)
    }

    /** The new day has a route of the same number. */
    private suspend fun changeDayAndRefresh() {
        changeDay()
        fixture.api.onCall(Endpoint.ROUTES, null)
        fixture.api.onCall(Endpoint.ROUTE_STATUSES, null)
        routes.refreshRoutes()
    }

    private suspend fun stored() = routes.routes.first()

    @Test
    fun `routes of the old day that arrive after a change are not stored`() =
        runTest {
            fixture.api.setRoutes(listOf(testRoute(ROUTE)))
            fixture.api.onCall(Endpoint.ROUTES) { runBlocking { changeDay() } }

            // A failed action would also leave nothing stored, as the answer would never come.
            assertThat(routes.refreshRoutes()).isEqualTo(Outcome.Success(Unit))

            assertThat(stored()).isEmpty()
        }

    @Test
    fun `statuses of the old day that arrive after a change are not stored`() =
        runTest {
            fixture.givenStored()
            fixture.api.setRoutes(listOf(testRoute(ROUTE, status = RouteStatus.SERVED)))
            fixture.api.onCall(Endpoint.ROUTE_STATUSES) {
                // The statuses are already answered; the new day's routes are not served.
                fixture.api.setRoutes(listOf(testRoute(ROUTE)))
                runBlocking { changeDayAndRefresh() }
            }

            assertThat(routes.refreshStatuses()).isEqualTo(Outcome.Success(Unit))

            assertThat(stored().single().status).isEqualTo(RouteStatus.NOT_SERVED)
        }

    @Test
    fun `a claim answered after a change is not stored`() =
        runTest {
            fixture.givenStored()
            fixture.api.onCall(Endpoint.LOCK) {
                // The claim is already answered; the new day's route is free.
                fixture.api.setRoutes(listOf(testRoute(ROUTE)))
                runBlocking { changeDayAndRefresh() }
            }

            assertThat(routes.claim(ROUTE)).isEqualTo(notFound)

            assertThat(stored().single().lock).isEqualTo(RouteLock.FREE)
        }

    @Test
    fun `products of the old day that arrive after a change are not stored`() =
        runTest {
            fixture.givenStored()
            fixture.api.setProducts(ROUTE, listOf(testProduct(1001, pick = testPick(sent = true))))
            fixture.api.onCall(Endpoint.PRODUCTS) { runBlocking { changeDayAndRefresh() } }

            assertThat(picking.refreshProducts(ROUTE)).isEqualTo(notFound)

            assertThat(picking.products(ROUTE).first()).isEmpty()
            assertThat(fixture.database.submittedPickDao().forRoute(ROUTE)).isEmpty()
        }

    @Test
    fun `a pick made for the old day is not stored on the new one`() =
        runTest {
            lateinit var save: Job
            fixture.guard.change {
                save = eagerly { picking.savePick(ROUTE, 1001, Quantity(1, 0)) }
                fixture.source.emit(AppSettings(salesDate = tomorrow))
            }
            save.join()

            assertThat(fixture.database.pickDao().forRoute(ROUTE)).isEmpty()
        }

    @Test
    fun `a refresh that waited for a change does not forget what was done on the new day`() =
        runTest {
            lateinit var refresh: Job
            fixture.guard.change {
                refresh = eagerly { routes.refreshRoutes() }
                fixture.database.workDao().claim(ROUTE, "101", tomorrow)
                fixture.source.emit(AppSettings(salesDate = tomorrow))
            }
            refresh.join()

            assertThat(fixture.database.routeOverrideDao().find(ROUTE)).isNotNull()
        }

    @Test
    fun `a pick made while the new day is being saved waits and is dropped`() =
        runTest {
            fixture.givenStored()
            lateinit var save: Job
            fixture.source.onSetWorkDay = {
                save = eagerly { picking.savePick(ROUTE, 1001, Quantity(1, 0)) }
            }

            changeDay()
            save.join()

            assertThat(fixture.database.pickDao().forRoute(ROUTE)).isEmpty()
        }

    @Test
    fun `a pick saved while the locks are freed keeps the work day`() =
        runTest {
            fixture.givenStored()
            routes.claim(ROUTE)
            fixture.api.onCall(Endpoint.UNLOCK) { runBlocking { picking.savePick(ROUTE, 1001, Quantity(1, 0)) } }

            assertThat(fixture.settingsRepository.setWorkDay("101", tomorrow))
                .isEqualTo(WorkDayResult.PICKS_WAITING)

            assertThat(fixture.database.pickDao().forRoute(ROUTE)).hasSize(1)
            assertThat(stored()).hasSize(1)
            assertThat(
                fixture.settingsRepository.settings
                    .first()
                    .salesDate,
            ).isNull()
        }

    @Test
    fun `a change made offline frees the locks of the old day later`() =
        runTest {
            fixture.givenStored()
            routes.claim(ROUTE)
            picking.savePick(ROUTE, 1001, Quantity(1, 0))
            fixture.api.offline = true

            assertThat(fixture.settingsRepository.setWorkDay("101", tomorrow, discardPicks = true))
                .isEqualTo(WorkDayResult.CHANGED)

            assertThat(fixture.scheduler.releases).containsExactly(WORK_DAY to ROUTE)
        }

    @Test
    fun `a change that does not go through leaves no release waiting`() =
        runTest {
            fixture.givenStored()
            routes.claim(ROUTE)
            fixture.api.refuseNext(Endpoint.UNLOCK, 503)
            fixture.api.onCall(Endpoint.UNLOCK) { runBlocking { picking.savePick(ROUTE, 1001, Quantity(1, 0)) } }

            assertThat(fixture.settingsRepository.setWorkDay("101", tomorrow))
                .isEqualTo(WorkDayResult.PICKS_WAITING)

            assertThat(fixture.scheduler.releases).isEmpty()
        }

    @Test
    fun `a submit that waited for a change is not stored`() =
        runTest {
            fixture.givenStored()
            picking.savePick(ROUTE, 1001, Quantity(1, 0))
            lateinit var submit: Deferred<Outcome<Unit>>
            fixture.guard.change {
                submit = backgroundScope.async(UnconfinedTestDispatcher(testScheduler)) { picking.submit(ROUTE) }
                fixture.source.emit(AppSettings(salesDate = tomorrow))
            }

            assertThat(submit.await()).isEqualTo(notFound)

            assertThat(fixture.database.pendingSubmissionDao().find(ROUTE)).isNull()
            assertThat(fixture.scheduler.scheduled).isEmpty()
        }

    @Test
    fun `leaving while the work day changes still finishes the change`() =
        runTest {
            fixture.givenStored()
            picking.savePick(ROUTE, 1001, Quantity(1, 0))
            picking.submit(ROUTE)

            cancelledOnCancelOfWork { changeDay() }

            assertThat(fixture.database.pendingSubmissionDao().find(ROUTE)).isNull()
            assertThat(stored()).isEmpty()
            assertThat(
                fixture.settingsRepository.settings
                    .first()
                    .salesDate,
            ).isEqualTo(tomorrow)
        }

    @Test
    fun `leaving while discarding still drops the submission`() =
        runTest {
            fixture.givenStored()
            picking.savePick(ROUTE, 1001, Quantity(1, 0))
            picking.submit(ROUTE)

            cancelledOnCancelOfWork { routes.discard(ROUTE) }

            assertThat(fixture.database.pendingSubmissionDao().find(ROUTE)).isNull()
        }

    @Test
    fun `leaving while submitting still stores and schedules the submission`() =
        runTest {
            // With a set sales date the clock is read only for the time of the submission.
            fixture.source.emit(AppSettings(salesDate = TODAY))
            fixture.givenStored()
            picking.savePick(ROUTE, 1001, Quantity(1, 0))
            val submit = launch { picking.submit(ROUTE) }
            fixture.clock.onRead = { submit.cancel() }

            submit.join()

            assertThat(submit.isCancelled).isTrue()
            assertThat(fixture.database.pendingSubmissionDao().find(ROUTE)).isNotNull()
            assertThat(fixture.scheduler.scheduled).containsExactly(ROUTE)
        }

    /** Cancels the caller of [block] the moment it cancels the work of a route. */
    private suspend fun TestScope.cancelledOnCancelOfWork(block: suspend () -> Unit) {
        val job = launch { block() }
        fixture.scheduler.onCancel = { job.cancel() }
        job.join()
        assertThat(job.isCancelled).isTrue()
    }

    /** Runs [block] at once, up to where it first has to wait. */
    private fun TestScope.eagerly(block: suspend () -> Unit): Job =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { block() }
}
