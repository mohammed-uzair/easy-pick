package com.mohammeduzair.easypick.feature.picking.pick

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.turbineScope
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.testing.FakePickingRepository
import com.mohammeduzair.easypick.core.testing.MainDispatcherRule
import com.mohammeduzair.easypick.core.testing.SavedPick
import com.mohammeduzair.easypick.core.testing.testPendingSubmission
import com.mohammeduzair.easypick.core.testing.testPick
import com.mohammeduzair.easypick.core.testing.testProduct
import com.mohammeduzair.easypick.feature.picking.VisibleProductOrder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class PickViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val products = listOf(1, 2, 3).map { testProduct(number = it, unitsPerCrate = 40) }
    private val picking = FakePickingRepository(mapOf(140 to products))
    private val order = VisibleProductOrder()
    private val feedback = FakeFeedbackPlayer()
    private val savedState = SavedStateHandle()

    private fun viewModel(product: Int = 1) = PickViewModel(140, product, picking, order, feedback, savedState)

    private fun TestScope.latest(state: ReceiveTurbine<PickState>): PickState {
        runCurrent()
        return state.expectMostRecentItem()
    }

    private fun withSheet(
        product: Int = 1,
        block: suspend TestScope.(PickViewModel, ReceiveTurbine<PickState>, ReceiveTurbine<PickEffect>) -> Unit,
    ) = runTest {
        val viewModel = viewModel(product)
        turbineScope {
            val state = viewModel.state.testIn(backgroundScope)
            val effects = viewModel.effects.testIn(backgroundScope)
            runCurrent()
            block(viewModel, state, effects)
            state.cancelAndIgnoreRemainingEvents()
            effects.cancelAndIgnoreRemainingEvents()
        }
    }

    private fun TestScope.send(
        viewModel: PickViewModel,
        intent: PickIntent,
    ) {
        viewModel.onIntent(intent)
        runCurrent()
    }

    private fun saved(
        product: Int,
        crates: Int,
        pieces: Int,
    ) = SavedPick(140, product, Quantity(crates, pieces))

    @Test
    fun `confirm saves the normalised quantity, gives feedback and shows the next product`() =
        withSheet { viewModel, state, _ ->
            send(viewModel, PickIntent.ConfirmClicked(1, "2", "95"))

            assertThat(picking.savedPicks).containsExactly(saved(1, 4, 15))
            assertThat(feedback.positiveCount).isEqualTo(1)
            assertThat(latest(state).productNumber).isEqualTo(2)
        }

    @Test
    fun `every crates and pieces vector is saved as specified`() =
        runTest {
            // crates, pieces, units per crate, saved crates, saved pieces
            val vectors =
                listOf(
                    listOf(2, 5, 12, 2, 5),
                    listOf(2, 30, 12, 4, 6),
                    listOf(0, 12, 12, 1, 0),
                    listOf(3, 4, 1, 7, 0),
                    listOf(0, 0, 24, 0, 0),
                    // No usable crate size: kept as typed.
                    listOf(5, 5, 0, 5, 5),
                    listOf(2, 95, 40, 4, 15),
                    listOf(0, 40, 40, 1, 0),
                    listOf(3, 0, 12, 3, 0),
                )
            vectors.forEach { (crates, pieces, unitsPerCrate, savedCrates, savedPieces) ->
                picking.emit(140, listOf(testProduct(number = 1, unitsPerCrate = unitsPerCrate)))

                PickViewModel(140, 1, picking, order, feedback, SavedStateHandle())
                    .onIntent(PickIntent.ConfirmClicked(1, "$crates", "$pieces"))
                runCurrent()

                assertThat(picking.savedPicks.last()).isEqualTo(saved(1, savedCrates, savedPieces))
            }
            assertThat(picking.savedPicks).hasSize(vectors.size)
        }

    @Test
    fun `empty fields count as zero and signs are dropped`() =
        withSheet { viewModel, _, _ ->
            send(viewModel, PickIntent.ConfirmClicked(1, "", "-7"))

            assertThat(picking.savedPicks).containsExactly(saved(1, 0, 7))
        }

    @Test
    fun `without units per crate the quantity is saved as typed`() =
        withSheet { viewModel, _, _ ->
            picking.emit(140, products.map { it.copy(unitsPerCrate = 0) })

            send(viewModel, PickIntent.ConfirmClicked(1, "2", "95"))

            assertThat(picking.savedPicks).containsExactly(saved(1, 2, 95))
        }

    @Test
    fun `a second confirm of the same product saves once`() =
        withSheet { viewModel, state, _ ->
            val answer = CompletableDeferred<Unit>()
            picking.onSavePick = { answer.await() }
            val confirm = PickIntent.ConfirmClicked(1, "1", "0")

            send(viewModel, confirm)
            send(viewModel, confirm)
            answer.complete(Unit)
            runCurrent()
            send(viewModel, confirm)

            assertThat(picking.savedPicks).hasSize(1)
            assertThat(latest(state).productNumber).isEqualTo(2)
        }

    @Test
    fun `confirm follows the order of the list and closes after its last product`() {
        order[140] = listOf(3, 1)
        withSheet(product = 3) { viewModel, state, effects ->
            send(viewModel, PickIntent.ConfirmClicked(3, "1", "0"))
            assertThat(latest(state).productNumber).isEqualTo(1)
            effects.expectNoEvents()

            send(viewModel, PickIntent.ConfirmClicked(1, "1", "0"))

            assertThat(effects.awaitItem()).isEqualTo(PickEffect.Close)
        }
    }

    @Test
    fun `saving a pick doesn't change the order taken when the sheet opened`() {
        order[140] = listOf(1, 2, 3)
        withSheet { viewModel, state, _ ->
            order[140] = listOf(1, 3)

            send(viewModel, PickIntent.SkipClicked)

            assertThat(latest(state).productNumber).isEqualTo(2)
        }
    }

    @Test
    fun `skip and previous change the product without saving`() =
        withSheet { viewModel, state, effects ->
            send(viewModel, PickIntent.QuantityEdited(1, "5", "6"))
            send(viewModel, PickIntent.SkipClicked)
            assertThat(latest(state).productNumber).isEqualTo(2)

            send(viewModel, PickIntent.PreviousClicked)

            val shown = latest(state)
            assertThat(shown.productNumber).isEqualTo(1)
            assertThat(shown.crates).isEmpty()
            assertThat(picking.savedPicks).isEmpty()
            effects.expectNoEvents()
        }

    @Test
    fun `previous at the first product closes`() =
        withSheet { viewModel, _, effects ->
            send(viewModel, PickIntent.PreviousClicked)

            assertThat(effects.awaitItem()).isEqualTo(PickEffect.Close)
        }

    @Test
    fun `skip at the last product closes`() =
        withSheet(product = 3) { viewModel, _, effects ->
            send(viewModel, PickIntent.SkipClicked)

            assertThat(effects.awaitItem()).isEqualTo(PickEffect.Close)
        }

    @Test
    fun `a saved quantity comes back`() {
        picking.emit(140, products.map { it.copy(pick = testPick(Quantity(4, 15))) })
        withSheet { _, state, _ ->
            val shown = latest(state)
            assertThat(shown.crates to shown.pieces).isEqualTo("4" to "15")
        }
    }

    @Test
    fun `a late edit of the product before is ignored`() =
        withSheet { viewModel, state, _ ->
            send(viewModel, PickIntent.SkipClicked)

            send(viewModel, PickIntent.QuantityEdited(1, "9", "9"))

            assertThat(latest(state).crates).isEmpty()
        }

    @Test
    fun `nothing is saved while the route waits to be sent`() =
        withSheet { viewModel, state, _ ->
            picking.emitPending(listOf(testPendingSubmission(140, SubmissionState.PENDING)))

            send(viewModel, PickIntent.ConfirmClicked(1, "1", "0"))

            assertThat(picking.savedPicks).isEmpty()
            assertThat(latest(state).productNumber).isEqualTo(1)
        }

    @Test
    fun `the product and the typed amounts survive process death`() =
        runTest {
            val first = viewModel()
            first.onIntent(PickIntent.SkipClicked)
            runCurrent()
            first.onIntent(PickIntent.QuantityEdited(2, "3", "7"))

            turbineScope {
                val state = viewModel().state.testIn(backgroundScope)

                val shown = latest(state)
                assertThat(shown.productNumber).isEqualTo(2)
                assertThat(shown.crates to shown.pieces).isEqualTo("3" to "7")
                state.cancelAndIgnoreRemainingEvents()
            }
        }
}
