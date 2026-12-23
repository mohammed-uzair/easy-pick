# Test examples

## Contents
- State function
- ViewModel
- Double tap and held calls
- UI test
- Effects in the Route
- Screenshot test

## State function
`feature/depots/src/test/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsStateTest.kt`
```kotlin
class DepotsStateTest {
    private val north = Depot("101", "North Gate")
    private val harbour = Depot("210", "Harbour")

    @Test
    fun `a refresh without content is loading, not refreshing`() {
        val state = depotsState(emptyList(), DepotsInput(isRefreshing = true))

        assertThat(state.isLoading).isTrue()
        assertThat(state.isRefreshing).isFalse()
    }

    @Test
    fun `a refresh behind content keeps the content`() {
        val state = depotsState(listOf(north), DepotsInput(isRefreshing = true))

        assertThat(state.isLoading).isFalse()
        assertThat(state.isRefreshing).isTrue()
        assertThat(state.depots).containsExactly(north)
    }
```

## ViewModel
`feature/depots/src/test/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsViewModelTest.kt`
```kotlin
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
```

## Double tap and held calls
`feature/depots/src/test/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsViewModelTest.kt`
```kotlin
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
```

## UI test
`feature/depots/src/test/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsScreenTest.kt`
```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class DepotsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val intents = mutableListOf<DepotsIntent>()

    private fun show(state: DepotsState) {
        composeRule.setContent { EasyPickTheme { DepotsScreen(state, intents::add) } }
    }

    @Test
    fun `tapping a depot reports its code`() {
        show(DepotsSamples.content)

        composeRule.onNodeWithText("Harbour").performClick()

        assertThat(intents).contains(DepotsIntent.DepotClicked("210"))
    }
```

## Effects in the Route
Passing a ViewModel built on a fake tests the Route without Hilt.

`feature/depots/src/test/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsScreenTest.kt`
```kotlin
    @Test
    fun `a message on screen does not hold back the next effect`() {
        val repository = FakeDepotRepository(listOf(Depot("101", "North Gate"), Depot("210", "Harbour")))
        repository.onSelect = { code ->
            if (code == "101") Outcome.Failure(AppError.Offline) else Outcome.Success(Unit)
        }
        val viewModel = DepotsViewModel(repository)
        val opened = mutableListOf<String>()
        composeRule.setContent {
            EasyPickTheme { DepotsRoute(onOpenDetail = opened::add, viewModel = viewModel) }
        }
        // The snackbar stays while the clock stands still.
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithText("North Gate").performClick()
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.onNodeWithText("You are offline. Check the connection.").assertExists()
        composeRule.onNodeWithText("Harbour").performClick()
        composeRule.mainClock.advanceTimeBy(500)

        composeRule.onNodeWithText("You are offline. Check the connection.").assertExists()
        assertThat(opened).containsExactly("210")
    }
}
```

## Screenshot test
Arabic needs both the qualifier (strings) and the layout direction.

`feature/depots/src/test/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsScreenshotTest.kt`
```kotlin
class DepotsScreenshotTest : ScreenshotTest() {
    private fun list(
        name: String,
        state: DepotsState,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) = capture(name, fontScale, layoutDirection) { DepotsScreen(state, onIntent = {}) }
```

`feature/depots/src/test/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsScreenshotTest.kt`
```kotlin
@Test
fun `large text`() = list("content_large_text", DepotsSamples.staleContent, fontScale = 1.5f)

@Test
@Config(qualifiers = "+ar")
fun arabic() = list("content_arabic", DepotsSamples.staleContent, layoutDirection = LayoutDirection.Rtl)
```
