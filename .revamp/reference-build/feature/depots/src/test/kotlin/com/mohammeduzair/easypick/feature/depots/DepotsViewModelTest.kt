package com.mohammeduzair.easypick.feature.depots

import app.cash.turbine.test
import app.cash.turbine.turbineScope
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.Depot
import com.mohammeduzair.easypick.core.navigation.DepotKey
import com.mohammeduzair.easypick.core.testing.FakeDepotRepository
import com.mohammeduzair.easypick.core.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class DepotsViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val north = Depot("101", "North Gate")
    private val harbour = Depot("210", "Harbour")
    private val repository = FakeDepotRepository(listOf(north, harbour))

    @Test
    fun `loading lasts until the first refresh answers`() =
        runTest {
            val answer = CompletableDeferred<Outcome<Unit>>()
            val empty = FakeDepotRepository().apply { onRefresh = { answer.await() } }

            DepotsViewModel(empty).state.test {
                assertThat(awaitItem().isLoading).isTrue()
                runCurrent()
                expectNoEvents()

                answer.complete(Outcome.Success(Unit))

                assertThat(awaitItem().isLoading).isFalse()
            }
        }

    @Test
    fun `a failed refresh keeps the content and reports the error`() =
        runTest {
            repository.onRefresh = { Outcome.Failure(AppError.Offline) }

            DepotsViewModel(repository).state.test {
                runCurrent()

                val state = expectMostRecentItem()
                assertThat(state.error).isEqualTo(AppError.Offline)
                assertThat(state.depots).containsExactly(north, harbour).inOrder()
            }
        }

    @Test
    fun `retry clears the error and refreshes again`() =
        runTest {
            val empty = FakeDepotRepository().apply { onRefresh = { Outcome.Failure(AppError.Timeout) } }
            val viewModel = DepotsViewModel(empty)

            viewModel.state.test {
                runCurrent()
                assertThat(expectMostRecentItem().error).isEqualTo(AppError.Timeout)

                empty.onRefresh = {
                    empty.emit(listOf(north))
                    Outcome.Success(Unit)
                }
                viewModel.onIntent(DepotsIntent.RetryClicked)
                runCurrent()

                val state = expectMostRecentItem()
                assertThat(state.error).isNull()
                assertThat(state.depots).containsExactly(north)
                assertThat(empty.refreshCount).isEqualTo(2)
            }
        }

    @Test
    fun `typing filters the list`() =
        runTest {
            val viewModel = DepotsViewModel(repository)

            viewModel.state.test {
                viewModel.onIntent(DepotsIntent.SearchChanged("21"))
                runCurrent()

                assertThat(expectMostRecentItem().depots).containsExactly(harbour)
            }
        }

    @Test
    fun `a clicked depot is selected before it opens`() =
        runTest {
            val answer = CompletableDeferred<Outcome<Unit>>()
            repository.onSelect = { answer.await() }
            val viewModel = DepotsViewModel(repository)

            viewModel.effects.test {
                viewModel.onIntent(DepotsIntent.DepotClicked("210"))
                runCurrent()
                expectNoEvents()

                answer.complete(Outcome.Success(Unit))

                assertThat(awaitItem()).isEqualTo(DepotsEffect.OpenDetail("210"))
                assertThat(repository.selectedCodes).containsExactly("210")
            }
        }

    @Test
    fun `a double tap selects once and opens once`() =
        runTest {
            val viewModel = DepotsViewModel(repository)

            viewModel.effects.test {
                viewModel.onIntent(DepotsIntent.DepotClicked("210"))
                viewModel.onIntent(DepotsIntent.DepotClicked("210"))
                runCurrent()

                assertThat(awaitItem()).isEqualTo(DepotsEffect.OpenDetail("210"))
                expectNoEvents()
                assertThat(repository.selectedCodes).containsExactly("210")
            }
        }

    @Test
    fun `a failed selection shows a message and allows another try`() =
        runTest {
            repository.onSelect = { Outcome.Failure(AppError.ServerFailure) }
            val viewModel = DepotsViewModel(repository)

            turbineScope {
                val state = viewModel.state.testIn(backgroundScope)
                val effects = viewModel.effects.testIn(backgroundScope)
                viewModel.onIntent(DepotsIntent.DepotClicked("210"))
                runCurrent()

                assertThat(effects.awaitItem()).isEqualTo(DepotsEffect.ShowMessage(AppError.ServerFailure))
                assertThat(state.expectMostRecentItem().selectingCode).isNull()

                viewModel.onIntent(DepotsIntent.DepotClicked("101"))
                runCurrent()
                assertThat(effects.awaitItem()).isEqualTo(DepotsEffect.ShowMessage(AppError.ServerFailure))
                assertThat(repository.selectedCodes).containsExactly("210", "101").inOrder()
                state.cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the detail shows the depot of its key`() =
        runTest {
            DepotDetailViewModel(DepotKey("210"), repository).state.test {
                runCurrent()

                assertThat(expectMostRecentItem()).isEqualTo(DepotDetailState("210", "Harbour"))
            }
        }
}
