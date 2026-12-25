# Test examples

## Contents
- State function
- ViewModel with state and effects
- Double tap and held calls
- Virtual time
- Late database rows
- UI test
- Effects in the Route
- Screenshot test
- Dialog screenshots

## State function
`feature/routes/src/test/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesStateTest.kt`
```kotlin
fun `served and serving counts count the full list, not the shown one`() {
    val state = routesState(routes, emptyList(), RoutesInput(query = "250", filter = dairyOnly))

    assertThat(state.servedCount).isEqualTo(1)
    assertThat(state.servingCount).isEqualTo(1)
    assertThat(state.totalCount).isEqualTo(3)
}
```

## ViewModel with state and effects
`withScreen` collects both, as a screen would.

`feature/routes/src/test/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesViewModelTest.kt`
```kotlin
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
```

## Double tap and held calls
`feature/routes/src/test/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesViewModelTest.kt`
```kotlin
fun `a double tap claims once and opens once`() =
    withScreen { viewModel, _, effects ->
        viewModel.onIntent(RoutesIntent.ClaimConfirmed(140))
        viewModel.onIntent(RoutesIntent.ClaimConfirmed(140))
        runCurrent()

        assertThat(effects.awaitItem()).isEqualTo(RoutesEffect.OpenProducts(140))
        effects.expectNoEvents()
        assertThat(routes.claimedNumbers).containsExactly(140)
    }
```

`feature/routes/src/test/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesViewModelTest.kt`
```kotlin
fun `no route can be tapped while one is being claimed`() {
    routes.onClaim = { CompletableDeferred<Outcome<Unit>>().await() }
    withScreen { viewModel, state, _ ->
        viewModel.onIntent(RoutesIntent.ClaimConfirmed(140))
        viewModel.onIntent(RoutesIntent.RouteClicked(250))

        val shown = latest(state)
```

## Virtual time
`feature/routes/src/test/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesViewModelTest.kt`
```kotlin
after(15.seconds - 1.milliseconds)
assertThat(routes.refreshStatusesCount).isEqualTo(0)
after(1.milliseconds)
assertThat(routes.refreshStatusesCount).isEqualTo(1)
after(15.seconds)
assertThat(routes.refreshStatusesCount).isEqualTo(2)
```

## Late database rows
A fake answers at once; delay it to test what shows in between.

`feature/routes/src/test/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesViewModelTest.kt`
```kotlin
// A database query answers a moment after the write that changed it has returned.
val slow =
    object : RouteRepository by stored {
        override val routes = stored.routes.onEach { delay(100.milliseconds) }
    }
```

## UI test
`feature/routes/src/test/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesScreenTest.kt`
```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], application = Application::class, qualifiers = "w411dp-h891dp")
class RoutesScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val intents = mutableListOf<RoutesIntent>()

    private fun show(state: RoutesState) {
        composeRule.setContent { EasyPickTheme { RoutesScreen(state, intents::add) } }
    }
```

## Effects in the Route
A ViewModel built on fakes tests the Route without Hilt.

`feature/routes/src/test/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesScreenTest.kt`
```kotlin
val viewModel = RoutesViewModel(routes, FakePickingRepository(), FakeSettingsRepository(), SavedStateHandle())
val opened = mutableListOf<Int>()
composeRule.setContent {
    EasyPickTheme { RoutesRoute(onOpenProducts = opened::add, onOpenScanner = {}, viewModel = viewModel) }
}

row("Route 129, Harbour").performClick()
tap("Serve")
composeRule.waitForIdle()
```

## Screenshot test
Arabic needs both the qualifier (strings) and the layout direction.

`feature/routes/src/test/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesScreenshotTest.kt`
```kotlin
private fun routes(
    name: String,
    state: RoutesState,
    fontScale: Float = 1f,
    layoutDirection: LayoutDirection = LayoutDirection.Ltr,
) = capture(name, fontScale, layoutDirection) { RoutesScreen(state, onIntent = {}) }
```

`feature/routes/src/test/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesScreenshotTest.kt`
```kotlin
fun largeText() = routes("content_large_text", RoutesSamples.offline, fontScale = 1.5f)

@Test
@Config(qualifiers = "+ar")
fun arabic() = routes("content_arabic", RoutesSamples.arabic, layoutDirection = LayoutDirection.Rtl)
```

## Dialog screenshots
A dialog has its own window: capture `isDialog()`.

`feature/routes/src/test/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesDialogScreenshotTest.kt`
```kotlin
    composeRule.setContent {
        EasyPickTheme(darkTheme = theme == "dark") { RoutesScreen(state, onIntent = {}) }
    }
    val options =
        RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = CHANGE_THRESHOLD))
    composeRule.onNode(isDialog()).captureRoboImage("${name}_$theme.png", options)
}
```
