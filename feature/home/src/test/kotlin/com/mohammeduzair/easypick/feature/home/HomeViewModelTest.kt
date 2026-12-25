package com.mohammeduzair.easypick.feature.home

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.testclock.TEST_ZONE
import com.mohammeduzair.easypick.core.testclock.TestClock
import com.mohammeduzair.easypick.core.testing.FakePickingRepository
import com.mohammeduzair.easypick.core.testing.FakeRouteRepository
import com.mohammeduzair.easypick.core.testing.FakeSettingsRepository
import com.mohammeduzair.easypick.core.testing.MainDispatcherRule
import com.mohammeduzair.easypick.core.testing.testRoute
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

class HomeViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val routes = FakeRouteRepository()
    private val clock = TestClock(Instant.parse("2026-03-14T08:00:00Z"))

    private fun viewModel() = HomeViewModel(routes, FakePickingRepository(), FakeSettingsRepository(), clock, TEST_ZONE)

    private fun TestScope.latest(state: ReceiveTurbine<HomeState>): HomeState {
        runCurrent()
        return state.expectMostRecentItem()
    }

    @Test
    fun `the continue card appears for a held route and goes once it is served`() =
        runTest {
            val held = testRoute(number = 140, status = RouteStatus.SERVING, lock = RouteLock.HELD_BY_ME)

            viewModel().state.test {
                assertThat(latest(this@test).continueRoute).isNull()

                routes.emit(listOf(held))
                assertThat(latest(this@test).continueRoute).isEqualTo(140)

                routes.emit(listOf(held.copy(status = RouteStatus.SERVED)))
                assertThat(latest(this@test).continueRoute).isNull()
            }
        }

    @Test
    fun `each resume refreshes, but not while a refresh is running`() =
        runTest {
            val answer = CompletableDeferred<Outcome<Unit>>()
            routes.onRefreshRoutes = { answer.await() }
            val viewModel = viewModel()

            viewModel.onIntent(HomeIntent.ScreenResumed)
            viewModel.onIntent(HomeIntent.ScreenResumed)
            runCurrent()
            assertThat(routes.refreshRoutesCount).isEqualTo(1)

            answer.complete(Outcome.Success(Unit))
            runCurrent()
            viewModel.onIntent(HomeIntent.ScreenResumed)
            runCurrent()
            assertThat(routes.refreshRoutesCount).isEqualTo(2)
        }

    @Test
    fun `a failed refresh shows the error and retry clears it`() =
        runTest {
            routes.onRefreshRoutes = { Outcome.Failure(AppError.Offline) }
            val viewModel = viewModel()

            viewModel.state.test {
                viewModel.onIntent(HomeIntent.ScreenResumed)
                assertThat(latest(this@test).error).isEqualTo(AppError.Offline)

                routes.onRefreshRoutes = { Outcome.Success(Unit) }
                viewModel.onIntent(HomeIntent.RetryClicked)
                assertThat(latest(this@test).error).isNull()
            }
        }

    @Test
    fun `continuing opens the products of that route`() =
        runTest {
            val viewModel = viewModel()

            viewModel.effects.test {
                viewModel.onIntent(HomeIntent.ContinueClicked(140))

                assertThat(awaitItem()).isEqualTo(HomeEffect.OpenProducts(140))
            }
        }
}
