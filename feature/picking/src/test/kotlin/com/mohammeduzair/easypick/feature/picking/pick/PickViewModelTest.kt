package com.mohammeduzair.easypick.feature.picking.pick

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.turbineScope
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.analytics.AnalyticsEvent
import com.mohammeduzair.easypick.core.analytics.Experiment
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
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

private data class Vector(
    val typed: Quantity,
    val unitsPerCrate: Int,
    val saved: Quantity,
)

private class MovableClock : Clock() {
    var now: Instant = Instant.EPOCH

    override fun instant(): Instant = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}

class PickViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val products = listOf(1, 2, 3).map { testProduct(number = it, unitsPerCrate = 40) }
    private val picking = FakePickingRepository(mapOf(140 to products))
    private val order = VisibleProductOrder()
    private val feedback = FakeFeedbackPlayer()
    private val savedState = SavedStateHandle()

    private val events = mutableListOf<AnalyticsEvent>()
    private val clock = MovableClock()
    private var treatment = false
    private val experimentReads = mutableListOf<Experiment>()

    private fun viewModel(
        product: Int = 1,
        handle: SavedStateHandle = savedState,
    ) = PickViewModel(
        140,
        product,
        picking,
        handle,
        PickSheetServices(order, feedback, tracker = { events += it }, clock = clock),
        experiments = {
            experimentReads += it
            treatment
        },
    )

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
            val vectors =
                listOf(
                    Vector(Quantity(2, 5), unitsPerCrate = 12, saved = Quantity(2, 5)),
                    Vector(Quantity(2, 30), unitsPerCrate = 12, saved = Quantity(4, 6)),
                    Vector(Quantity(0, 12), unitsPerCrate = 12, saved = Quantity(1, 0)),
                    Vector(Quantity(3, 4), unitsPerCrate = 1, saved = Quantity(7, 0)),
                    Vector(Quantity(0, 0), unitsPerCrate = 24, saved = Quantity(0, 0)),
                    // No usable crate size: kept as typed.
                    Vector(Quantity(5, 5), unitsPerCrate = 0, saved = Quantity(5, 5)),
                    Vector(Quantity(2, 95), unitsPerCrate = 40, saved = Quantity(4, 15)),
                    Vector(Quantity(0, 40), unitsPerCrate = 40, saved = Quantity(1, 0)),
                    Vector(Quantity(3, 0), unitsPerCrate = 12, saved = Quantity(3, 0)),
                )
            vectors.forEach { vector ->
                picking.emit(140, listOf(testProduct(number = 1, unitsPerCrate = vector.unitsPerCrate)))
                val typed = vector.typed

                viewModel(handle = SavedStateHandle())
                    .onIntent(PickIntent.ConfirmClicked(1, "${typed.crates}", "${typed.pieces}"))
                runCurrent()

                assertThat(picking.savedPicks.last()).isEqualTo(SavedPick(140, 1, vector.saved))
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
            assertThat(effects.awaitItem()).isEqualTo(PickEffect.Moved(1))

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
            assertThat(effects.awaitItem()).isEqualTo(PickEffect.Moved(2))
            assertThat(effects.awaitItem()).isEqualTo(PickEffect.Moved(1))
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
    fun `a requested product takes over with empty fields and the order of the list now`() {
        order[140] = listOf(1, 2, 3)
        withSheet { viewModel, state, effects ->
            send(viewModel, PickIntent.QuantityEdited(1, "5", "6"))
            order[140] = listOf(3, 2)

            send(viewModel, PickIntent.ProductRequested(3))

            val shown = latest(state)
            assertThat(shown.productNumber).isEqualTo(3)
            assertThat(shown.crates to shown.pieces).isEqualTo("" to "")
            effects.expectNoEvents()
            send(viewModel, PickIntent.SkipClicked)
            assertThat(latest(state).productNumber).isEqualTo(2)
        }
    }

    @Test
    fun `requesting the shown product keeps the typed amounts`() =
        withSheet { viewModel, state, _ ->
            send(viewModel, PickIntent.QuantityEdited(1, "5", "6"))

            send(viewModel, PickIntent.ProductRequested(1))

            val shown = latest(state)
            assertThat(shown.crates to shown.pieces).isEqualTo("5" to "6")
        }

    @Test
    fun `a product requested while another is saved stays shown`() =
        withSheet { viewModel, state, effects ->
            val answer = CompletableDeferred<Unit>()
            picking.onSavePick = { answer.await() }
            send(viewModel, PickIntent.ConfirmClicked(1, "1", "0"))

            send(viewModel, PickIntent.ProductRequested(3))
            answer.complete(Unit)
            runCurrent()

            assertThat(latest(state).productNumber).isEqualTo(3)
            assertThat(picking.savedPicks).containsExactly(saved(1, 1, 0))
            effects.expectNoEvents()
        }

    @Test
    fun `a sheet that asked to close takes input again for a requested product`() =
        withSheet(product = 3) { viewModel, _, effects ->
            send(viewModel, PickIntent.SkipClicked)
            assertThat(effects.awaitItem()).isEqualTo(PickEffect.Close)

            send(viewModel, PickIntent.ProductRequested(3))
            send(viewModel, PickIntent.ConfirmClicked(3, "1", "0"))

            assertThat(picking.savedPicks).containsExactly(saved(3, 1, 0))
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

    private fun confirmed(
        product: Int,
        seconds: Long,
        matchesTarget: Boolean,
    ) = AnalyticsEvent.PickConfirmed(product, seconds, matchesTarget, usedFillTarget = false)

    @Test
    fun `opening and confirming a product are tracked with the time taken`() {
        picking.emit(140, products.map { it.copy(freshLoad = Quantity(2, 0)) })
        withSheet { viewModel, _, _ ->
            assertThat(events).containsExactly(AnalyticsEvent.ProductOpened(1))
            clock.now = clock.now.plusSeconds(7)

            // One crate and a crate's worth of pieces are the two crates of the target.
            send(viewModel, PickIntent.ConfirmClicked(1, "1", "40"))
            clock.now = clock.now.plusSeconds(3)
            send(viewModel, PickIntent.ConfirmClicked(2, "1", "0"))

            assertThat(events)
                .containsExactly(
                    AnalyticsEvent.ProductOpened(1),
                    confirmed(1, seconds = 7, matchesTarget = true),
                    AnalyticsEvent.ProductOpened(2),
                    confirmed(2, seconds = 3, matchesTarget = false),
                    AnalyticsEvent.ProductOpened(3),
                ).inOrder()
        }
    }

    @Test
    fun `a pick never matches the target without units per crate`() =
        withSheet { viewModel, _, _ ->
            picking.emit(140, products.map { it.copy(unitsPerCrate = 0, freshLoad = Quantity(1, 0)) })

            send(viewModel, PickIntent.ConfirmClicked(1, "1", "0"))

            assertThat(events).contains(confirmed(1, seconds = 0, matchesTarget = false))
        }

    @Test
    fun `no pick is tracked while the route waits to be sent`() =
        withSheet { viewModel, _, _ ->
            picking.emitPending(listOf(testPendingSubmission(140, SubmissionState.PENDING)))

            send(viewModel, PickIntent.ConfirmClicked(1, "1", "0"))

            assertThat(events).containsExactly(AnalyticsEvent.ProductOpened(1))
        }

    private val twoCrates = Quantity(2, 0)

    @Test
    fun `the control variant offers no target to fill`() =
        withSheet { _, state, _ ->
            assertThat(latest(state).targetFill).isNull()
        }

    @Test
    fun `the treatment variant offers the fresh load and is read once for each product`() {
        treatment = true
        withSheet { viewModel, state, _ ->
            assertThat(latest(state).targetFill).isEqualTo(twoCrates)

            // Neither typing nor a change of the data asks again.
            send(viewModel, PickIntent.QuantityEdited(1, "1", "0"))
            picking.emit(140, products.map { it.copy(truckStock = Quantity(9, 0)) })
            runCurrent()
            assertThat(experimentReads).containsExactly(Experiment.PICK_FILL_TARGET)

            send(viewModel, PickIntent.SkipClicked)
            send(viewModel, PickIntent.ProductRequested(2))

            assertThat(experimentReads).hasSize(2)
        }
    }

    @Test
    fun `there is nothing to fill without units per crate or with an empty fresh load`() {
        treatment = true
        withSheet { _, state, _ ->
            picking.emit(140, products.map { it.copy(unitsPerCrate = 0) })
            assertThat(latest(state).targetFill).isNull()

            picking.emit(140, products.map { it.copy(freshLoad = Quantity(0, 0)) })
            assertThat(latest(state).targetFill).isNull()
        }
    }

    @Test
    fun `a locked route offers no target to fill`() {
        treatment = true
        picking.emitPending(listOf(testPendingSubmission(140, SubmissionState.PENDING)))
        withSheet { _, state, _ ->
            assertThat(latest(state).targetFill).isNull()
        }
    }

    @Test
    fun `only a pick after the button was used says so`() {
        treatment = true
        withSheet { viewModel, _, _ ->
            send(viewModel, PickIntent.FillTargetClicked(1))
            send(viewModel, PickIntent.ConfirmClicked(1, "2", "0"))
            // A late click for the product before is ignored.
            send(viewModel, PickIntent.FillTargetClicked(1))
            send(viewModel, PickIntent.ConfirmClicked(2, "2", "0"))

            assertThat(events.filterIsInstance<AnalyticsEvent.PickConfirmed>().map { it.usedFillTarget })
                .containsExactly(true, false)
                .inOrder()
        }
    }
}
