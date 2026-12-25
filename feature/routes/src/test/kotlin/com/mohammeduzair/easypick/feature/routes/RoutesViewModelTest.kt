package com.mohammeduzair.easypick.feature.routes

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import app.cash.turbine.turbineScope
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.RouteRepository
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.Category
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.testing.FakePickingRepository
import com.mohammeduzair.easypick.core.testing.FakeRouteRepository
import com.mohammeduzair.easypick.core.testing.FakeSettingsRepository
import com.mohammeduzair.easypick.core.testing.MainDispatcherRule
import com.mohammeduzair.easypick.core.testing.testProduct
import com.mohammeduzair.easypick.core.testing.testRoute
import com.mohammeduzair.easypick.core.ui.UiText
import com.mohammeduzair.easypick.core.ui.toUiText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class RoutesViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val free = testRoute(number = 140)
    private val served = testRoute(number = 141, status = RouteStatus.SERVED)
    private val taken = testRoute(number = 142, status = RouteStatus.SERVING, lock = RouteLock.HELD_BY_OTHER)
    private val dairy = testRoute(number = 250, groups = setOf(ProductGroup.DAIRY))
    private val routes = FakeRouteRepository(listOf(free, served, taken, dairy))
    private val picking = FakePickingRepository()
    private val settings = FakeSettingsRepository()

    private val savedState = SavedStateHandle()

    private fun viewModel(repository: RouteRepository = routes) =
        RoutesViewModel(repository, picking, settings, savedState)

    private fun TestScope.after(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    private fun TestScope.latest(state: ReceiveTurbine<RoutesState>): RoutesState {
        runCurrent()
        return state.expectMostRecentItem()
    }

    /** Runs [block] with the state collected, as a screen would. */
    private fun withScreen(
        block: suspend TestScope.(RoutesViewModel, ReceiveTurbine<RoutesState>, ReceiveTurbine<RoutesEffect>) -> Unit,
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

    @Test
    fun `loading lasts until the first refresh answers`() =
        runTest {
            val answer = CompletableDeferred<Outcome<Unit>>()
            val empty = FakeRouteRepository().apply { onRefreshRoutes = { answer.await() } }

            viewModel(empty).state.test {
                assertThat(awaitItem().isLoading).isTrue()
                runCurrent()
                expectNoEvents()

                answer.complete(Outcome.Success(Unit))

                assertThat(awaitItem().isLoading).isFalse()
            }
        }

    @Test
    fun `a failed refresh keeps the list and reports the error until retried`() {
        routes.onRefreshRoutes = { Outcome.Failure(AppError.Offline) }
        withScreen { viewModel, state, _ ->
            val failed = latest(state)
            assertThat(failed.routes).hasSize(4)
            assertThat(failed.error).isEqualTo(AppError.Offline)

            routes.onRefreshRoutes = { Outcome.Success(Unit) }
            viewModel.onIntent(RoutesIntent.RetryClicked)

            assertThat(latest(state).error).isNull()
            assertThat(routes.refreshRoutesCount).isEqualTo(2)
        }
    }

    @Test
    fun `no empty list shows while the refreshed rows are still on their way`() =
        runTest {
            val stored = FakeRouteRepository()
            stored.onRefreshRoutes = {
                stored.emit(listOf(free))
                Outcome.Success(Unit)
            }
            // A database query answers a moment after the write that changed it has returned.
            val slow =
                object : RouteRepository by stored {
                    override val routes = stored.routes.onEach { delay(100.milliseconds) }
                }

            viewModel(slow).state.test {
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
    fun `the error goes once the server answers the polling again`() {
        routes.onRefreshRoutes = { Outcome.Failure(AppError.Offline) }
        routes.onRefreshStatuses = { Outcome.Failure(AppError.Offline) }
        withScreen { _, state, _ ->
            after(15.seconds)
            assertThat(latest(state).error).isEqualTo(AppError.Offline)

            routes.onRefreshRoutes = { Outcome.Success(Unit) }
            routes.onRefreshStatuses = { Outcome.Success(Unit) }
            after(30.seconds)

            assertThat(latest(state).error).isNull()
            assertThat(routes.refreshRoutesCount).isEqualTo(2)
        }
    }

    @Test
    fun `the search text survives process death`() {
        withScreen { viewModel, _, _ -> viewModel.onIntent(RoutesIntent.SearchChanged("25")) }
        withScreen { _, state, _ ->
            val restored = latest(state)
            assertThat(restored.query).isEqualTo("25")
            assertThat(restored.routes.map { it.number }).containsExactly(250)
        }
    }

    @Test
    fun `a second refresh waits for the first`() {
        routes.onRefreshRoutes = { CompletableDeferred<Outcome<Unit>>().await() }
        withScreen { viewModel, _, _ ->
            viewModel.onIntent(RoutesIntent.RefreshRequested)
            runCurrent()

            assertThat(routes.refreshRoutesCount).isEqualTo(1)
        }
    }

    @Test
    fun `a new depot code loads the routes again`() = reloadsFor(AppSettings(depotCode = "202"))

    @Test
    fun `a new sales date loads the routes again`() = reloadsFor(AppSettings(salesDate = LocalDate(2026, 1, 2)))

    private fun reloadsFor(changed: AppSettings) =
        withScreen { _, _, _ ->
            settings.emit(changed)
            runCurrent()

            assertThat(routes.refreshRoutesCount).isEqualTo(2)
        }

    @Test
    fun `a change of another setting does not load the routes again`() =
        withScreen { _, _, _ ->
            settings.emit(AppSettings(routeFilter = ListFilter(categories = setOf(Category.Dairy))))
            runCurrent()

            assertThat(routes.refreshRoutesCount).isEqualTo(1)
        }

    @Test
    fun `a work day changed during a refresh is loaded instead`() {
        val first = CompletableDeferred<Outcome<Unit>>()
        val unknownDepot = AppError.Api(ApiErrorCode.DEPOT_NOT_FOUND)
        routes.onRefreshRoutes = { first.await() }
        withScreen { _, state, _ ->
            routes.onRefreshRoutes = { Outcome.Failure(unknownDepot) }
            settings.emit(AppSettings(depotCode = "202"))
            assertThat(latest(state).error).isEqualTo(unknownDepot)
            assertThat(routes.refreshRoutesCount).isEqualTo(2)

            first.complete(Outcome.Failure(AppError.Offline))
            runCurrent()

            state.expectNoEvents()
        }
    }

    @Test
    fun `search narrows the filtered list and the counts stay`() =
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.FilterChanged(ListFilter(categories = setOf(Category.Dairy))))
            viewModel.onIntent(RoutesIntent.SearchChanged("25"))

            val shown = latest(state)
            assertThat(shown.routes.map { it.number }).containsExactly(250)
            assertThat(shown.servedCount).isEqualTo(1)
            assertThat(shown.servingCount).isEqualTo(1)
            assertThat(shown.totalCount).isEqualTo(4)
        }

    @Test
    fun `the remembered filter applies and a change is remembered`() {
        val remembered = ListFilter(categories = setOf(Category.Dairy))
        settings.emit(AppSettings(routeFilter = remembered))
        withScreen { viewModel, state, _ ->
            assertThat(latest(state).filter).isEqualTo(remembered)

            viewModel.onIntent(RoutesIntent.FilterChanged(ListFilter()))

            assertThat(latest(state).routes).hasSize(4)
            assertThat(settings.setRouteFilters).containsExactly(ListFilter())
        }
    }

    @Test
    fun `the filter sheet opens and closes`() =
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.FilterClicked)
            assertThat(latest(state).isFilterOpen).isTrue()

            viewModel.onIntent(RoutesIntent.DialogDismissed)
            assertThat(latest(state).isFilterOpen).isFalse()
        }

    @Test
    fun `search uses the Arabic names once the language is Arabic`() {
        routes.emit(listOf(free.copy(nameArabic = "الميناء")))
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.LanguageChanged(arabic = true))
            viewModel.onIntent(RoutesIntent.SearchChanged("الميناء"))

            assertThat(latest(state).routes).hasSize(1)
        }
    }

    @Test
    fun `a number typed in Arabic digits finds the route`() =
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.SearchChanged("\u0662\u0665\u0660"))

            assertThat(latest(state).routes.map { it.number }).containsExactly(250)
        }

    @Test
    fun `a served route and a route of another device only inform`() =
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.RouteClicked(141))
            assertThat(latest(state).dialog).isEqualTo(RoutesDialog.AlreadyServed(141))

            viewModel.onIntent(RoutesIntent.RouteClicked(142))
            assertThat(latest(state).dialog).isEqualTo(RoutesDialog.LockedByOther(142))

            assertThat(routes.claimedNumbers).isEmpty()
        }

    @Test
    fun `a claimed route loads its products and then opens`() =
        withScreen { viewModel, state, effects ->
            viewModel.onIntent(RoutesIntent.RouteClicked(140))
            assertThat(latest(state).dialog).isEqualTo(RoutesDialog.ConfirmClaim(140))

            viewModel.onIntent(RoutesIntent.ClaimConfirmed(140))
            runCurrent()

            assertThat(effects.awaitItem()).isEqualTo(RoutesEffect.OpenProducts(140))
            assertThat(routes.claimedNumbers).containsExactly(140)
            assertThat(picking.refreshedRoutes).containsExactly(140)
            val after = latest(state)
            assertThat(after.dialog).isNull()
            assertThat(after.claimingRoute).isNull()
        }

    @Test
    fun `a route tapped in a filtered list is the route that opens`() =
        withScreen { viewModel, state, effects ->
            viewModel.onIntent(RoutesIntent.SearchChanged("25"))
            val tapped = latest(state).routes.single().number

            viewModel.onIntent(RoutesIntent.RouteClicked(tapped))
            runCurrent()
            viewModel.onIntent(RoutesIntent.ClaimConfirmed(tapped))
            runCurrent()

            assertThat(effects.awaitItem()).isEqualTo(RoutesEffect.OpenProducts(250))
            assertThat(routes.claimedNumbers).containsExactly(250)
        }

    @Test
    fun `a double tap claims once and opens once`() =
        withScreen { viewModel, _, effects ->
            viewModel.onIntent(RoutesIntent.ClaimConfirmed(140))
            viewModel.onIntent(RoutesIntent.ClaimConfirmed(140))
            runCurrent()

            assertThat(effects.awaitItem()).isEqualTo(RoutesEffect.OpenProducts(140))
            effects.expectNoEvents()
            assertThat(routes.claimedNumbers).containsExactly(140)
        }

    @Test
    fun `no route can be tapped while one is being claimed`() {
        routes.onClaim = { CompletableDeferred<Outcome<Unit>>().await() }
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.ClaimConfirmed(140))
            viewModel.onIntent(RoutesIntent.RouteClicked(250))

            val shown = latest(state)
            assertThat(shown.claimingRoute).isEqualTo(140)
            assertThat(shown.dialog).isNull()
        }
    }

    @Test
    fun `stored products open the route although the refresh failed`() {
        picking.onRefreshProducts = { Outcome.Failure(AppError.Offline) }
        picking.emit(140, listOf(testProduct()))
        withScreen { viewModel, _, effects ->
            viewModel.onIntent(RoutesIntent.ClaimConfirmed(140))
            runCurrent()

            assertThat(effects.awaitItem()).isEqualTo(RoutesEffect.OpenProducts(140))
        }
    }

    @Test
    fun `without stored products a failed refresh shows a message`() {
        picking.onRefreshProducts = { Outcome.Failure(AppError.Offline) }
        withScreen { viewModel, state, effects ->
            viewModel.onIntent(RoutesIntent.ClaimConfirmed(140))
            runCurrent()

            assertThat(effects.awaitItem()).isEqualTo(RoutesEffect.ShowMessage(AppError.Offline.toUiText()))
            assertThat(latest(state).claimingRoute).isNull()
        }
    }

    @Test
    fun `a claim refused because the route is locked says so`() =
        refusedClaim(ApiErrorCode.ROUTE_LOCKED, RoutesDialog.LockedByOther(140))

    @Test
    fun `a claim refused because the route is served says so`() =
        refusedClaim(ApiErrorCode.ROUTE_ALREADY_SERVED, RoutesDialog.AlreadyServed(140))

    private fun refusedClaim(
        code: ApiErrorCode,
        dialog: RoutesDialog,
    ) {
        routes.onClaim = { Outcome.Failure(AppError.Api(code)) }
        withScreen { viewModel, state, effects ->
            viewModel.onIntent(RoutesIntent.ClaimConfirmed(140))

            assertThat(latest(state).dialog).isEqualTo(dialog)
            effects.expectNoEvents()
            assertThat(picking.refreshedRoutes).isEmpty()
        }
    }

    @Test
    fun `a failed claim ends the progress and allows another try`() {
        routes.onClaim = { Outcome.Failure(AppError.ServerFailure) }
        withScreen { viewModel, state, effects ->
            repeat(2) {
                viewModel.onIntent(RoutesIntent.ClaimConfirmed(140))
                runCurrent()

                assertThat(effects.awaitItem())
                    .isEqualTo(RoutesEffect.ShowMessage(AppError.ServerFailure.toUiText()))
                assertThat(latest(state).claimingRoute).isNull()
            }
        }
    }

    @Test
    fun `a closed information dialog stays closed when the data changes`() =
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.RouteClicked(141))
            runCurrent()
            viewModel.onIntent(RoutesIntent.DialogDismissed)
            routes.emit(listOf(served))

            assertThat(latest(state).dialog).isNull()
        }

    @Test
    fun `a status update in a filtered list changes the route it belongs to`() =
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.SearchChanged("25"))
            routes.emit(listOf(free, served, taken, dairy.copy(status = RouteStatus.SERVED)))

            val shown = latest(state)
            assertThat(shown.routes.single().number).isEqualTo(250)
            assertThat(shown.routes.single().status).isEqualTo(RouteStatus.SERVED)
        }

    @Test
    fun `asking to scan opens the scanner`() =
        withScreen { viewModel, _, effects ->
            viewModel.onIntent(RoutesIntent.ScanClicked)

            assertThat(effects.awaitItem()).isEqualTo(RoutesEffect.OpenScanner)
        }

    @Test
    fun `a code of one route asks to serve it, even when the filter hides it`() =
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.FilterChanged(ListFilter(categories = setOf(Category.Dairy))))

            viewModel.onIntent(RoutesIntent.CodeScanned(" 140\n"))

            val shown = latest(state)
            assertThat(shown.dialog).isEqualTo(RoutesDialog.ConfirmClaim(140))
            assertThat(shown.query).isEmpty()
        }

    @Test
    fun `a scanned route that can't be served says why`() =
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.CodeScanned("141"))
            assertThat(latest(state).dialog).isEqualTo(RoutesDialog.AlreadyServed(141))

            viewModel.onIntent(RoutesIntent.CodeScanned("142"))
            assertThat(latest(state).dialog).isEqualTo(RoutesDialog.LockedByOther(142))
        }

    @Test
    fun `a code of several routes or of none goes to the search`() =
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.CodeScanned("14"))
            val several = latest(state)
            assertThat(several.query).isEqualTo("14")
            assertThat(several.routes).hasSize(3)
            assertThat(several.dialog).isNull()

            viewModel.onIntent(RoutesIntent.CodeScanned("999"))
            val none = latest(state)
            assertThat(none.query).isEqualTo("999")
            assertThat(none.routes).isEmpty()
            assertThat(none.dialog).isNull()
        }

    @Test
    fun `a blank code changes nothing`() =
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.SearchChanged("25"))

            viewModel.onIntent(RoutesIntent.CodeScanned("  "))

            val shown = latest(state)
            assertThat(shown.query).isEqualTo("25")
            assertThat(shown.dialog).isNull()
        }

    @Test
    fun `a spoken route number asks to serve that route`() =
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.Spoken("start serving 1 4 0"))

            assertThat(latest(state).dialog).isEqualTo(RoutesDialog.ConfirmClaim(140))
        }

    @Test
    fun `a spoken number of no route says so`() =
        withScreen { viewModel, state, effects ->
            viewModel.onIntent(RoutesIntent.Spoken("start serving 999"))
            runCurrent()

            assertThat(effects.awaitItem()).isEqualTo(RoutesEffect.ShowUnknownRoute(999))
            assertThat(latest(state).dialog).isNull()
        }

    @Test
    fun `start serving without a number shows a hint instead of failing`() =
        withScreen { viewModel, state, effects ->
            viewModel.onIntent(RoutesIntent.Spoken("start serving"))

            val message = UiText.Resource(R.string.routes_voice_number_hint)
            assertThat(effects.awaitItem()).isEqualTo(RoutesEffect.ShowMessage(message))
            assertThat(latest(state).dialog).isNull()
        }

    @Test
    fun `other speech is searched for`() =
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.Spoken("250"))

            val shown = latest(state)
            assertThat(shown.query).isEqualTo("250")
            assertThat(shown.routes.map { it.number }).containsExactly(250)
            assertThat(shown.dialog).isNull()
        }

    @Test
    fun `one polling loop asks every 15 seconds however many collect`() =
        runTest {
            val viewModel = viewModel()
            val first = viewModel.state.launchIn(backgroundScope)
            val second = viewModel.state.launchIn(backgroundScope)
            runCurrent()

            after(15.seconds - 1.milliseconds)
            assertThat(routes.refreshStatusesCount).isEqualTo(0)
            after(1.milliseconds)
            assertThat(routes.refreshStatusesCount).isEqualTo(1)
            after(15.seconds)
            assertThat(routes.refreshStatusesCount).isEqualTo(2)

            first.cancel()
            second.cancel()
        }

    @Test
    fun `polling slows down after failures, never past 2 minutes, and recovers`() =
        runTest {
            routes.onRefreshStatuses = { Outcome.Failure(AppError.Offline) }
            val screen = viewModel().state.launchIn(backgroundScope)
            runCurrent()

            // Each wait that follows a failure is twice the one before, up to two minutes.
            listOf(15.seconds, 30.seconds, 1.minutes, 2.minutes, 2.minutes).forEachIndexed { index, wait ->
                after(wait - 1.milliseconds)
                assertThat(routes.refreshStatusesCount).isEqualTo(index)
                after(1.milliseconds)
                assertThat(routes.refreshStatusesCount).isEqualTo(index + 1)
            }

            routes.onRefreshStatuses = { Outcome.Success(Unit) }
            after(2.minutes)
            assertThat(routes.refreshStatusesCount).isEqualTo(6)
            after(15.seconds)
            assertThat(routes.refreshStatusesCount).isEqualTo(7)

            screen.cancel()
        }

    @Test
    fun `polling stops when nobody has looked for 5 seconds`() =
        runTest {
            val screen = viewModel().state.launchIn(backgroundScope)
            runCurrent()
            after(15.seconds)

            screen.cancel()
            after(5.seconds)
            after(5.minutes)

            assertThat(routes.refreshStatusesCount).isEqualTo(1)
        }

    @Test
    fun `a link to a stored route asks before claiming it`() =
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.LinkOpened(140))

            assertThat(latest(state).dialog).isEqualTo(RoutesDialog.ConfirmClaim(140))
            assertThat(routes.claimedNumbers).isEmpty()
            assertThat(routes.refreshRoutesCount).isEqualTo(1)
        }

    @Test
    fun `a link to a served route says so`() =
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.LinkOpened(141))

            assertThat(latest(state).dialog).isEqualTo(RoutesDialog.AlreadyServed(141))
        }

    @Test
    fun `a link to a route another picker holds says so`() =
        withScreen { viewModel, state, _ ->
            viewModel.onIntent(RoutesIntent.LinkOpened(142))

            assertThat(latest(state).dialog).isEqualTo(RoutesDialog.LockedByOther(142))
        }

    @Test
    fun `a link to a route that is not stored yet refreshes first`() =
        withScreen { viewModel, state, _ ->
            routes.onRefreshRoutes = {
                routes.emit(listOf(testRoute(number = 129)))
                Outcome.Success(Unit)
            }

            viewModel.onIntent(RoutesIntent.LinkOpened(129))

            assertThat(latest(state).dialog).isEqualTo(RoutesDialog.ConfirmClaim(129))
            assertThat(routes.refreshRoutesCount).isEqualTo(2)
            assertThat(routes.claimedNumbers).isEmpty()
        }

    @Test
    fun `a link to an unknown route reports its number`() =
        withScreen { viewModel, state, effects ->
            viewModel.onIntent(RoutesIntent.LinkOpened(999))

            assertThat(effects.awaitItem()).isEqualTo(RoutesEffect.ShowUnknownRoute(999))
            assertThat(latest(state).dialog).isNull()
        }

    @Test
    fun `a link whose refresh fails shows the reason`() =
        withScreen { viewModel, state, effects ->
            routes.onRefreshRoutes = { Outcome.Failure(AppError.Offline) }

            viewModel.onIntent(RoutesIntent.LinkOpened(999))

            assertThat(effects.awaitItem()).isEqualTo(RoutesEffect.ShowMessage(AppError.Offline.toUiText()))
            assertThat(latest(state).dialog).isNull()
        }
}
