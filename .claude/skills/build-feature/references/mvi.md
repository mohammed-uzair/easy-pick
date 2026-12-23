# Contract, ViewModel, effects

## Contents
- State
- Intents and effects
- State function
- ViewModel
- Collecting effects

## State
One `@Immutable` data class. Lists are `ImmutableList`. Content, refresh and error are separate fields, so a failed refresh keeps the content. Keep what is needed to tell the states apart: here `totalCount` separates "nothing matches" from "nothing there".

`feature/depots/src/main/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsContract.kt`
```kotlin
/** The defaults are the first frame. */
@Immutable
internal data class DepotsState(
    /** What the list shows: the depots that match [query]. */
    val depots: ImmutableList<Depot> = persistentListOf(),
    /** All depots, so that "nothing matches" differs from "there are none". */
    val totalCount: Int = 0,
    val query: String = "",
    /** A refresh is running and there is nothing to show yet. */
    val isLoading: Boolean = true,
    /** A refresh is running behind content. */
    val isRefreshing: Boolean = false,
    /** The last refresh failed. */
    val error: AppError? = null,
    val selectingCode: String? = null,
)
```

## Intents and effects
Intents say what the user did, not what should happen. Effects are only for what can't be state: navigation and snackbars. An effect carries data (`AppError`), never a finished sentence.

`feature/depots/src/main/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsContract.kt`
```kotlin
internal sealed interface DepotsIntent {
    data class SearchChanged(
        val text: String,
    ) : DepotsIntent

    data class DepotClicked(
        val code: String,
    ) : DepotsIntent

    data object RefreshRequested : DepotsIntent

    data object RetryClicked : DepotsIntent
}

internal sealed interface DepotsEffect {
    data class OpenDetail(
        val code: String,
    ) : DepotsEffect

    data class ShowMessage(
        val error: AppError,
    ) : DepotsEffect
}
```

## State function
A top-level pure function builds the whole state from the repository data and the input. All logic about what the screen shows goes here, where a test needs no ViewModel.

`feature/depots/src/main/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsViewModel.kt`
```kotlin
/** Everything the user or a running call changed. The depots themselves stay in the repository. */
internal data class DepotsInput(
    val query: String = "",
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val selectingCode: String? = null,
)

internal fun depotsState(
    depots: List<Depot>,
    input: DepotsInput,
) = DepotsState(
    depots = depots.matching(input.query).toImmutableList(),
    totalCount = depots.size,
    query = input.query,
    isLoading = depots.isEmpty() && input.isRefreshing,
    isRefreshing = depots.isNotEmpty() && input.isRefreshing,
    error = input.error,
    selectingCode = input.selectingCode,
)
```

## ViewModel
`MviViewModel` (in `:core:mvi`) provides `effects`, `sendEffect` and `asState`. Declare `input` above `state`, and `state` above `init`: they are initialised in that order.

Repositories return `Outcome` and don't throw, so there is no `try` here.

`feature/depots/src/main/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsViewModel.kt`
```kotlin
@HiltViewModel
internal class DepotsViewModel
    @Inject
    constructor(
        private val repository: DepotRepository,
    ) : MviViewModel<DepotsState, DepotsIntent, DepotsEffect>() {
        private val input = MutableStateFlow(DepotsInput())

        override val state: StateFlow<DepotsState> =
            combine(repository.depots, input, ::depotsState).asState(DepotsState())

        init {
            refresh()
        }

        override fun onIntent(intent: DepotsIntent) {
            when (intent) {
                is DepotsIntent.SearchChanged -> input.update { it.copy(query = intent.text) }
                is DepotsIntent.DepotClicked -> select(intent.code)
                DepotsIntent.RefreshRequested, DepotsIntent.RetryClicked -> refresh()
            }
        }

        private fun refresh() {
            if (input.value.isRefreshing) return
            // Set before launching, so that no frame shows "there are no depots" first.
            input.update { it.copy(isRefreshing = true, error = null) }
            viewModelScope.launch {
                val outcome = repository.refresh()
                input.update { it.copy(isRefreshing = false, error = (outcome as? Outcome.Failure)?.error) }
            }
        }

        private fun select(code: String) {
            if (input.value.selectingCode != null) return
            // Set before launching: a second tap arrives before the coroutine has run.
            input.update { it.copy(selectingCode = code) }
            viewModelScope.launch {
                when (val outcome = repository.select(code)) {
                    is Outcome.Success -> sendEffect(DepotsEffect.OpenDetail(code))
                    is Outcome.Failure -> sendEffect(DepotsEffect.ShowMessage(outcome.error))
                }
                input.update { it.copy(selectingCode = null) }
            }
        }
    }
```

Work that should only run while the screen is visible (polling, for example) belongs in a flow inside `combine`, not in `init`.

## Collecting effects
`CollectEffects` delivers each effect once, only while the screen is started. Its callback doesn't suspend.

`feature/depots/src/main/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsScreen.kt`
```kotlin
@Composable
internal fun DepotsRoute(
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DepotsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is DepotsEffect.OpenDetail -> {
                onOpenDetail(effect.code)
            }

            // Launched: showSnackbar suspends until the message is gone, and the next effect must not wait.
            is DepotsEffect.ShowMessage -> {
                scope.launch { snackbarHostState.showSnackbar(resources.getString(effect.error.messageRes())) }
            }
        }
    }
    DepotsScreen(state, viewModel::onIntent, modifier, snackbarHostState)
}
```
