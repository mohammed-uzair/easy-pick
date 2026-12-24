package com.mohammeduzair.easypick.feature.picking

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import app.cash.turbine.turbineScope
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.analytics.AnalyticsEvent
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.PickingRepository
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.SortField
import com.mohammeduzair.easypick.core.testing.FakePickingRepository
import com.mohammeduzair.easypick.core.testing.FakeRouteRepository
import com.mohammeduzair.easypick.core.testing.FakeSettingsRepository
import com.mohammeduzair.easypick.core.testing.MainDispatcherRule
import com.mohammeduzair.easypick.core.testing.testPick
import com.mohammeduzair.easypick.core.testing.testProduct
import com.mohammeduzair.easypick.core.testing.testRoute
import com.mohammeduzair.easypick.core.ui.UiText
import com.mohammeduzair.easypick.core.ui.toUiText
import com.mohammeduzair.easypick.feature.picking.pick.FakeFeedbackPlayer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

class ProductsViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val arabic = Locale.forLanguageTag("ar-u-nu-arab")
    private val milk = testProduct(number = 1, name = "Milk")
    private val bread = testProduct(number = 2, name = "Bread")
    private val brownBread = testProduct(number = 3, name = "Brown bread")
    private val routes = FakeRouteRepository(listOf(testRoute(number = 140), testRoute(number = 141)))
    private val picking = FakePickingRepository(mapOf(140 to listOf(milk, bread, brownBread)))
    private val settings = FakeSettingsRepository()
    private val order = VisibleProductOrder()
    private val feedback = FakeFeedbackPlayer()
    private val events = mutableListOf<AnalyticsEvent>()

    private fun viewModel(
        route: Int = 140,
        repository: PickingRepository = picking,
        savedState: SavedStateHandle = SavedStateHandle(),
    ) = ProductsViewModel(
        route,
        ProductsRepositories(routes, repository, settings),
        order,
        feedback,
        tracker = { events += it },
        savedState,
    )

    private fun picked(vararg numbers: Int) {
        picking.emit(
            140,
            listOf(milk, bread, brownBread).map {
                if (it.number in numbers) it.copy(pick = testPick()) else it
            },
        )
    }

    private fun TestScope.latest(state: ReceiveTurbine<ProductsState>): ProductsState {
        runCurrent()
        return state.expectMostRecentItem()
    }

    /** Runs [block] with the state collected, as a screen would. */
    private fun withScreen(
        block: suspend TestScope.(
            ProductsViewModel,
            ReceiveTurbine<ProductsState>,
            ReceiveTurbine<ProductsEffect>,
        ) -> Unit,
    ) = runTest {
        val viewModel = viewModel()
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
        viewModel: ProductsViewModel,
        vararg intents: ProductsIntent,
    ) {
        intents.forEach(viewModel::onIntent)
        runCurrent()
    }

    @Test
    fun `each new screen tracks that its route was opened`() =
        runTest {
            viewModel(route = 140)
            viewModel(route = 141)

            assertThat(events)
                .containsExactly(AnalyticsEvent.RouteOpened(140), AnalyticsEvent.RouteOpened(141))
                .inOrder()
        }

    @Test
    fun `a screen restored from its saved state is not tracked again`() =
        runTest {
            val savedState = SavedStateHandle()
            viewModel(savedState = savedState)
            events.clear()

            viewModel(savedState = savedState)

            assertThat(events).isEmpty()
        }

    @Test
    fun `the picked count follows the list`() =
        withScreen { _, state, _ ->
            assertThat(latest(state).pickedCount).isEqualTo(0)

            picked(1, 2)

            val shown = latest(state)
            assertThat(shown.pickedCount).isEqualTo(2)
            assertThat(shown.totalCount).isEqualTo(3)
        }

    @Test
    fun `each route has its own state`() =
        runTest {
            picking.emit(141, listOf(testProduct(number = 9)))
            turbineScope {
                val first = viewModel(140).state.testIn(backgroundScope)
                val second = viewModel(141).state.testIn(backgroundScope)

                assertThat(latest(first).products.map { it.number }).containsExactly(1, 2, 3)
                assertThat(latest(second).products.map { it.number }).containsExactly(9)
                first.cancelAndIgnoreRemainingEvents()
                second.cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `filtering neither downloads again nor loses picks`() =
        withScreen { viewModel, state, _ ->
            picked(2)
            val filter = ListFilter(sortField = SortField.Description)

            send(viewModel, ProductsIntent.FilterClicked, ProductsIntent.FilterChanged(filter))

            val shown = latest(state)
            assertThat(shown.products.first().status).isEqualTo(PickStatus.PICKED)
            assertThat(shown.pickedCount).isEqualTo(1)
            assertThat(picking.refreshedRoutes).containsExactly(140)
            assertThat(settings.setProductFilters).containsExactly(filter)
        }

    @Test
    fun `the remembered filter is applied`() =
        runTest {
            settings.emit(AppSettings(productFilter = ListFilter(descending = true)))
            turbineScope {
                val state = viewModel().state.testIn(backgroundScope)

                assertThat(latest(state).products.map { it.number }).containsExactly(3, 2, 1).inOrder()
                state.cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a clicked product of a filtered list opens by number with the shown order`() =
        withScreen { viewModel, _, effects ->
            send(viewModel, ProductsIntent.SearchChanged("bread"), ProductsIntent.ProductClicked(3))

            assertThat(effects.awaitItem()).isEqualTo(ProductsEffect.OpenPick(3))
            assertThat(order[140]).containsExactly(2, 3).inOrder()
        }

    @Test
    fun `a search with exactly one result opens it`() =
        withScreen { viewModel, _, effects ->
            send(viewModel, ProductsIntent.SearchChanged("milk"), ProductsIntent.SearchSubmitted)

            assertThat(effects.awaitItem()).isEqualTo(ProductsEffect.OpenPick(1))
        }

    @Test
    fun `a search with several results opens nothing`() =
        withScreen { viewModel, _, effects ->
            send(viewModel, ProductsIntent.SearchChanged("bread"), ProductsIntent.SearchSubmitted)

            effects.expectNoEvents()
        }

    private val barcoded = listOf(milk.copy(barcode = "4000001"), bread.copy(barcode = "4000002"), brownBread)

    @Test
    fun `the scan button opens the scanner`() =
        withScreen { viewModel, _, effects ->
            send(viewModel, ProductsIntent.ScanClicked)

            assertThat(effects.awaitItem()).isEqualTo(ProductsEffect.OpenScanner)
        }

    @Test
    fun `a scanned barcode opens its product, even one the search hides`() =
        withScreen { viewModel, _, effects ->
            picking.emit(140, barcoded)

            send(viewModel, ProductsIntent.SearchChanged("bread"), ProductsIntent.CodeScanned(" 4000001 "))

            assertThat(effects.awaitItem()).isEqualTo(ProductsEffect.OpenPick(1))
            assertThat(feedback.negativeCount).isEqualTo(0)
        }

    @Test
    fun `an unknown barcode warns and names the code`() =
        withScreen { viewModel, _, effects ->
            picking.emit(140, barcoded)

            send(viewModel, ProductsIntent.CodeScanned("999"))

            val message = UiText.Resource(R.string.products_unknown_barcode, listOf("999"))
            assertThat(effects.awaitItem()).isEqualTo(ProductsEffect.ShowMessage(message))
            assertThat(feedback.negativeCount).isEqualTo(1)
            effects.expectNoEvents()
        }

    @Test
    fun `a blank code is ignored`() =
        withScreen { viewModel, _, effects ->
            send(viewModel, ProductsIntent.CodeScanned("  "))

            effects.expectNoEvents()
            assertThat(feedback.negativeCount).isEqualTo(0)
        }

    @Test
    fun `nothing is scanned or opened while the route is being discarded`() =
        withScreen { viewModel, _, effects ->
            picking.emit(140, barcoded)
            val answer = CompletableDeferred<Outcome<Unit>>()
            routes.onDiscard = { answer.await() }

            // The first code is still being looked up when the discard starts.
            send(viewModel, ProductsIntent.CodeScanned("4000001"), ProductsIntent.DiscardClicked)
            send(viewModel, ProductsIntent.CodeScanned("999"), ProductsIntent.ScanClicked)

            effects.expectNoEvents()
            assertThat(feedback.negativeCount).isEqualTo(0)
            answer.complete(Outcome.Success(Unit))
            runCurrent()
            assertThat(effects.awaitItem()).isEqualTo(ProductsEffect.Close())
            effects.expectNoEvents()
        }

    @Test
    fun `finishing with nothing picked only informs`() =
        withScreen { viewModel, state, effects ->
            send(viewModel, ProductsIntent.FinishClicked)

            assertThat(latest(state).dialog).isEqualTo(ProductsDialog.NothingPicked)
            assertThat(picking.submittedRoutes).isEmpty()
            effects.expectNoEvents()
        }

    @Test
    fun `finishing with open items asks first`() =
        withScreen { viewModel, state, effects ->
            picked(1)

            send(viewModel, ProductsIntent.FinishClicked)

            assertThat(latest(state).dialog).isEqualTo(ProductsDialog.ConfirmFinish(openCount = 2))
            assertThat(picking.submittedRoutes).isEmpty()

            send(viewModel, ProductsIntent.FinishConfirmed)

            assertThat(picking.submittedRoutes).containsExactly(140)
            assertThat(effects.awaitItem()).isEqualTo(
                ProductsEffect.Close(UiText.Resource(R.string.products_finished, listOf("140"))),
            )
        }

    @Test
    fun `finishing with all picked submits at once and only once`() =
        withScreen { viewModel, _, effects ->
            picked(1, 2, 3)

            send(viewModel, ProductsIntent.FinishClicked, ProductsIntent.FinishClicked)

            assertThat(picking.submittedRoutes).containsExactly(140)
            assertThat(effects.awaitItem()).isInstanceOf(ProductsEffect.Close::class.java)
            effects.expectNoEvents()
        }

    @Test
    fun `a failed submit stays on the route and can be repeated`() =
        withScreen { viewModel, state, effects ->
            picking.onSubmit = { Outcome.Failure(AppError.Offline) }

            send(viewModel, ProductsIntent.TryAgainClicked)

            assertThat(effects.awaitItem()).isEqualTo(ProductsEffect.ShowMessage(AppError.Offline.toUiText()))
            assertThat(latest(state).isBusy).isFalse()
            send(viewModel, ProductsIntent.TryAgainClicked)
            assertThat(picking.submittedRoutes).containsExactly(140, 140)
        }

    @Test
    fun `trying again stays on the route`() =
        withScreen { viewModel, _, effects ->
            send(viewModel, ProductsIntent.TryAgainClicked)

            assertThat(picking.submittedRoutes).containsExactly(140)
            effects.expectNoEvents()
        }

    @Test
    fun `back with unsent picks asks`() =
        withScreen { viewModel, state, effects ->
            picked(1)

            send(viewModel, ProductsIntent.BackClicked)

            assertThat(latest(state).dialog).isEqualTo(ProductsDialog.ConfirmLeave)
            effects.expectNoEvents()

            send(viewModel, ProductsIntent.KeepAndLeaveClicked)

            assertThat(effects.awaitItem()).isEqualTo(ProductsEffect.Close())
            assertThat(routes.discardedNumbers).isEmpty()
        }

    @Test
    fun `back without unsent picks leaves at once`() =
        withScreen { viewModel, _, effects ->
            send(viewModel, ProductsIntent.BackClicked)

            assertThat(effects.awaitItem()).isEqualTo(ProductsEffect.Close())
        }

    @Test
    fun `discarding offline leaves the route and says the lock stays`() =
        withScreen { viewModel, _, effects ->
            routes.onDiscard = { Outcome.Failure(AppError.Offline) }

            send(viewModel, ProductsIntent.DiscardClicked)

            assertThat(routes.discardedNumbers).containsExactly(140)
            assertThat(effects.awaitItem()).isEqualTo(
                ProductsEffect.Close(UiText.Resource(R.string.products_discarded_offline)),
            )
        }

    @Test
    fun `a second discard or back is ignored while the first runs`() =
        withScreen { viewModel, _, effects ->
            val answer = CompletableDeferred<Outcome<Unit>>()
            routes.onDiscard = { answer.await() }

            val discard = ProductsIntent.DiscardClicked
            send(viewModel, discard, discard, ProductsIntent.BackClicked)
            effects.expectNoEvents()
            answer.complete(Outcome.Success(Unit))
            runCurrent()

            assertThat(effects.awaitItem()).isEqualTo(ProductsEffect.Close())
            assertThat(routes.discardedNumbers).containsExactly(140)
            effects.expectNoEvents()
        }

    @Test
    fun `no product opens while the route is being discarded`() =
        withScreen { viewModel, _, effects ->
            val answer = CompletableDeferred<Outcome<Unit>>()
            routes.onDiscard = { answer.await() }

            // The first tap is still reading the products when the discard starts.
            send(viewModel, ProductsIntent.ProductClicked(1), ProductsIntent.DiscardClicked)
            send(viewModel, ProductsIntent.ProductClicked(2))
            send(viewModel, ProductsIntent.SearchChanged("milk"), ProductsIntent.SearchSubmitted)
            effects.expectNoEvents()
            answer.complete(Outcome.Success(Unit))
            runCurrent()

            assertThat(effects.awaitItem()).isEqualTo(ProductsEffect.Close())
            effects.expectNoEvents()
        }

    @Test
    fun `discard on the banner deletes nothing before it is confirmed`() =
        withScreen { viewModel, state, effects ->
            send(viewModel, ProductsIntent.DiscardRequested)

            assertThat(latest(state).dialog).isEqualTo(ProductsDialog.ConfirmDiscard)
            assertThat(routes.discardedNumbers).isEmpty()
            effects.expectNoEvents()

            send(viewModel, ProductsIntent.DialogDismissed)

            assertThat(latest(state).dialog).isNull()
            assertThat(routes.discardedNumbers).isEmpty()

            send(viewModel, ProductsIntent.DiscardRequested, ProductsIntent.DiscardClicked)

            assertThat(routes.discardedNumbers).containsExactly(140)
            assertThat(effects.awaitItem()).isEqualTo(ProductsEffect.Close())
        }

    @Test
    fun `a failed refresh keeps the products and reports the error`() =
        runTest {
            picking.onRefreshProducts = { Outcome.Failure(AppError.ServerFailure) }
            turbineScope {
                val state = viewModel().state.testIn(backgroundScope)

                val shown = latest(state)
                assertThat(shown.products).hasSize(3)
                assertThat(shown.error).isEqualTo(AppError.ServerFailure)
                state.cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `no empty list shows while the refreshed rows are still on their way`() =
        runTest {
            val stored = FakePickingRepository()
            stored.onRefreshProducts = {
                stored.emit(140, listOf(milk))
                Outcome.Success(Unit)
            }
            // A database query answers a moment after the write that changed it has returned.
            val slow =
                object : PickingRepository by stored {
                    override fun products(routeNumber: Int) =
                        stored.products(routeNumber).onEach { delay(100.milliseconds) }
                }

            viewModel(repository = slow).state.test {
                var shown = awaitItem()
                while (shown.totalCount == 0) {
                    assertThat(shown.isLoading).isTrue()
                    shown = awaitItem()
                }
                assertThat(shown.isLoading).isFalse()
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the search text survives process death`() =
        runTest {
            val savedState = SavedStateHandle()
            viewModel(savedState = savedState).onIntent(ProductsIntent.SearchChanged("milk"))

            turbineScope {
                val state = viewModel(savedState = savedState).state.testIn(backgroundScope)

                val shown = latest(state)
                assertThat(shown.query).isEqualTo("milk")
                assertThat(shown.products.map { it.number }).containsExactly(1)
                state.cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `names are shown in the language of the app`() =
        withScreen { viewModel, state, _ ->
            picking.emit(140, listOf(milk.copy(nameArabic = "حليب")))

            send(viewModel, ProductsIntent.LanguageChanged(arabic))

            assertThat(latest(state).products.single().name).isEqualTo("حليب")
        }

    @Test
    fun `a number searched in Arabic digits finds its product`() =
        withScreen { viewModel, state, _ ->
            send(viewModel, ProductsIntent.SearchChanged("\u0662"))

            assertThat(latest(state).products.map { it.number }).containsExactly(2)
        }

    @Test
    fun `the finished message has the digits of the app language`() =
        withScreen { viewModel, _, effects ->
            picked(1, 2, 3)

            send(viewModel, ProductsIntent.LanguageChanged(arabic), ProductsIntent.FinishClicked)

            val message = UiText.Resource(R.string.products_finished, listOf("\u0661\u0664\u0660"))
            assertThat(effects.awaitItem()).isEqualTo(ProductsEffect.Close(message))
        }
}
