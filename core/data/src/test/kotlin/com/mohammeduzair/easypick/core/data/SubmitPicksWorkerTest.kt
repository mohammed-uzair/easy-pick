package com.mohammeduzair.easypick.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker.Result
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.analytics.AnalyticsEvent
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.PendingSubmission
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.testing.testRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SubmitPicksWorkerTest {
    private val fixture = DataFixture()
    private val picking = fixture.picking

    @After
    fun close() = fixture.close()

    private suspend fun givenSubmitted(vararg picks: Pair<Int, Quantity>) {
        fixture.givenStored()
        fixture.routes.claim(ROUTE)
        picks.forEach { (product, quantity) -> picking.savePick(ROUTE, product, quantity) }
        picking.submit(ROUTE)
        fixture.calls.clear()
        fixture.api.clearCalls()
    }

    private suspend fun givenSubmitted() = givenSubmitted(1001 to Quantity(2, 0))

    private suspend fun route() = checkNotNull(fixture.routes.route(ROUTE).first())

    private suspend fun picks() = picking.products(ROUTE).first().map { it.pick }

    private suspend fun pending() = picking.pendingSubmissions.first()

    private suspend fun sheets() =
        fixture.database
            .savedPaperDao()
            .all()
            .sumOf { it.sheets }

    @Test
    fun `all picked ends as served, sent and counted as saved paper`() =
        runTest {
            givenSubmitted(1001 to Quantity(2, 0), 1002 to Quantity(2, 0))

            assertThat(fixture.worker().doWork()).isEqualTo(Result.success())

            assertThat(route().status).isEqualTo(RouteStatus.SERVED)
            assertThat(route().lock).isEqualTo(RouteLock.FREE)
            assertThat(picks().map { it?.sent }).containsExactly(true, true)
            assertThat(pending()).isEmpty()
            assertThat(sheets()).isEqualTo(1)
            assertThat(fixture.events).containsExactly(AnalyticsEvent.RouteSubmitted(ROUTE, RouteStatus.SERVED))
        }

    @Test
    fun `some picked ends as partially served`() =
        runTest {
            givenSubmitted()

            fixture.worker().doWork()

            assertThat(route().status).isEqualTo(RouteStatus.PARTIALLY_SERVED)
            assertThat(fixture.events)
                .containsExactly(AnalyticsEvent.RouteSubmitted(ROUTE, RouteStatus.PARTIALLY_SERVED))
        }

    @Test
    fun `a second submit sends the earlier picks with the new ones`() =
        runTest {
            givenSubmitted()
            fixture.worker().doWork()
            picking.savePick(ROUTE, 1002, Quantity(1, 0))

            picking.submit(ROUTE)
            fixture.worker().doWork()

            assertThat(fixture.remotePicks.submitted.last())
                .containsExactly(1001, Quantity(2, 0), 1002, Quantity(1, 0))
        }

    @Test
    fun `the depot and date of the submission are sent, not the current ones`() =
        runTest {
            givenSubmitted()
            fixture.source.emit(AppSettings(depotCode = "202", salesDate = TODAY.plusDays(3)))

            fixture.worker().doWork()

            assertThat(fixture.calls).containsExactly(Call("submit", "101", TODAY, ROUTE))
            assertThat(fixture.api.calls).isEmpty()
        }

    @Test
    fun `a refresh that answers the old status after a submit changes nothing on screen`() =
        runTest {
            givenSubmitted()
            fixture.api.setRoutes(listOf(testRoute(ROUTE, status = RouteStatus.NOT_SERVED)))
            fixture.routes.refreshStatuses()
            assertThat(route().status).isEqualTo(RouteStatus.SERVING)
            fixture.worker().doWork()

            fixture.routes.refreshStatuses()
            fixture.routes.refreshRoutes()
            picking.refreshProducts(ROUTE)

            assertThat(route().status).isEqualTo(RouteStatus.PARTIALLY_SERVED)
            assertThat(picks().first()?.quantity).isEqualTo(Quantity(2, 0))
        }

    @Test
    fun `a server failure is retried and the submission stays pending`() = assertRetried(AppError.ServerFailure)

    @Test
    fun `no connection is retried`() = assertRetried(AppError.Offline)

    @Test
    fun `a timeout is retried`() = assertRetried(AppError.Timeout)

    @Test
    fun `a refused submission is marked failed with its code and keeps the picks`() =
        assertFailed(AppError.Api(ApiErrorCode.ROUTE_LOCKED), ApiErrorCode.ROUTE_LOCKED)

    @Test
    fun `an unexpected error is marked failed without a code`() =
        assertFailed(AppError.Unexpected(IllegalStateException()), code = null)

    @Test
    fun `a discarded submission sends nothing`() =
        runTest {
            givenSubmitted()
            fixture.routes.discard(ROUTE)
            fixture.calls.clear()
            fixture.api.clearCalls()

            assertThat(fixture.worker().doWork()).isEqualTo(Result.success())

            assertThat(fixture.calls).isEmpty()
            assertThat(fixture.api.calls).isEmpty()
            assertThat(fixture.events).isEmpty()
        }

    @Test
    fun `an answer that arrives after a discard writes nothing`() =
        runTest {
            givenSubmitted()
            fixture.remotePicks.onSubmit = { fixture.routes.discard(ROUTE) }

            fixture.worker().doWork()

            assertThat(route().status).isEqualTo(RouteStatus.NOT_SERVED)
            assertThat(picks()).containsExactly(null, null)
            assertThat(sheets()).isEqualTo(0)
            assertThat(fixture.events).isEmpty()
        }

    @Test
    fun `an answer that arrives after a new work day writes nothing`() =
        runTest {
            givenSubmitted()
            fixture.remotePicks.onSubmit = {
                fixture.settingsRepository.setWorkDay("202", null, discardPicks = true)
            }

            fixture.worker().doWork()

            assertThat(fixture.database.routeOverrideDao().find(ROUTE)).isNull()
            assertThat(fixture.database.submittedPickDao().forRoute(ROUTE)).isEmpty()
            assertThat(sheets()).isEqualTo(0)
            assertThat(fixture.events).isEmpty()
        }

    @Test
    fun `picks changed while sending are kept`() =
        runTest {
            givenSubmitted()
            fixture.remotePicks.onSubmit = { picking.savePick(ROUTE, 1001, Quantity(1, 0)) }

            fixture.worker().doWork()

            assertThat(picks().first()?.quantity).isEqualTo(Quantity(1, 0))
            assertThat(picks().first()?.sent).isFalse()
            assertThat(route().status).isEqualTo(RouteStatus.PARTIALLY_SERVED)
            assertThat(route().lock).isEqualTo(RouteLock.FREE)
        }

    @Test
    fun `a refusal does not mark a newer submission as failed`() =
        runTest {
            givenSubmitted()
            fixture.remotePicks.submitResult = Outcome.Failure(AppError.Api(ApiErrorCode.ROUTE_LOCKED))
            fixture.remotePicks.onSubmit = {
                val pending = fixture.database.pendingSubmissionDao()
                val row = checkNotNull(pending.find(ROUTE))
                pending.upsert(row.copy(createdAt = row.createdAt.plusSeconds(1)))
            }

            fixture.worker().doWork()

            assertThat(pending()).containsExactly(PendingSubmission(ROUTE, SubmissionState.PENDING, null))
        }

    private fun assertRetried(error: AppError) =
        runTest {
            givenSubmitted()
            fixture.remotePicks.submitResult = Outcome.Failure(error)

            assertThat(fixture.worker().doWork()).isEqualTo(Result.retry())

            assertThat(pending()).containsExactly(PendingSubmission(ROUTE, SubmissionState.PENDING, null))
            assertThat(picks().first()?.sent).isFalse()
            assertThat(fixture.events).isEmpty()
        }

    private fun assertFailed(
        error: AppError,
        code: ApiErrorCode?,
    ) = runTest {
        givenSubmitted()
        fixture.remotePicks.submitResult = Outcome.Failure(error)

        assertThat(fixture.worker().doWork()).isEqualTo(Result.failure())

        assertThat(pending()).containsExactly(PendingSubmission(ROUTE, SubmissionState.FAILED, code))
        assertThat(picks().first()?.quantity).isEqualTo(Quantity(2, 0))
        assertThat(picks().first()?.sent).isFalse()
        assertThat(fixture.events).isEmpty()
    }
}
