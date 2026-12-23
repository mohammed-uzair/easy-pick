# Contract, ViewModel, effects

## Contents
- State
- Intents and effects
- State function
- Input and saved state
- Rows after a refresh
- Busy flags and double taps
- Work while the screen is visible
- Collecting effects

## State
One `@Immutable` data class with `ImmutableList` lists. Content, refresh and error are separate fields, so a failed refresh keeps the content. Text that depends on data and language (a name) is chosen here, not in a composable.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesContract.kt`
```kotlin
/** The defaults are the first frame. */
@Immutable
internal data class RoutesState(
    /** A refresh is running and there is nothing to show yet. */
    val isLoading: Boolean = true,
    /** What the list shows: searched, filtered and sorted. */
    val routes: ImmutableList<RouteItem> = persistentListOf(),
    val servedCount: Int = 0,
    val servingCount: Int = 0,
    /** All routes, so that "nothing matches" differs from "there are none". */
    val totalCount: Int = 0,
    val query: String = "",
    val filter: ListFilter = ListFilter(),
    val isFilterOpen: Boolean = false,
    /** A refresh is running behind content. */
```

## Intents and effects
Intents say what the user did. Effects are only for navigation and messages; a message travels as `UiText`, while the state keeps `error: AppError?`.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesContract.kt`
```kotlin
internal sealed interface RoutesEffect {
    data class OpenProducts(
        val number: Int,
    ) : RoutesEffect

    data class ShowMessage(
        val message: UiText,
    ) : RoutesEffect
}
```

## State function
A top-level pure function builds the whole state from repository data and input.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesViewModel.kt`
```kotlin
return RoutesState(
    isLoading = routes.isEmpty() && input.isRefreshing,
    routes =
        routes
            .matching(input.query, filter, input.arabic)
            .map {
                val name = displayedName(it.name, it.nameArabic, input.arabic)
                RouteItem(it.number, name, it.status, it.lock, submissions[it.number])
            }.toImmutableList(),
```

## Input and saved state
The ViewModel keeps only what the user or a running call changed. Typed text goes into `SavedStateHandle` too: the text field restores its own, and the two must agree after process death.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesViewModel.kt`
```kotlin
/** The search text survives process death, like the text in the field. */
private val input = MutableStateFlow(RoutesInput(query = savedState[KEY_QUERY] ?: ""))
```

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesViewModel.kt`
```kotlin
private fun search(query: String) {
    savedState[KEY_QUERY] = query
    input.update { it.copy(query = query) }
}
```

## Rows after a refresh
A refresh returns before the running database query has the new rows. Without this, one frame says the list is empty.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesViewModel.kt`
```kotlin
private val routes =
    input
        .map { it.loads }
        .distinctUntilChanged()
        .flatMapLatest { loads -> routeRepository.routes.map { loads to it } }
```

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesViewModel.kt`
```kotlin
) { (loads, routes), pending, input, _ ->
    // Until the rows of the last refresh are here, it still counts as running.
    val refreshing = input.isRefreshing || loads < input.loads
    routesState(routes, pending, input.copy(isRefreshing = refreshing))
}.asState(RoutesState())
```

## Busy flags and double taps
Set the flag before `launch`.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesViewModel.kt`
```kotlin
private fun claim(number: Int) {
    if (input.value.claimingRoute != null) return
    // Set before launching: a second tap arrives before the coroutine has run.
    input.update { it.copy(claimingRoute = number, dialog = null) }
    viewModelScope.launch {
        when (val outcome = routeRepository.claim(number)) {
            is Outcome.Success -> openProducts(number)
            is Outcome.Failure -> refused(number, outcome.error)
        }
        input.update { it.copy(claimingRoute = null) }
    }
```

## Work while the screen is visible
Polling is one more input of the `combine` behind `state`, not a job in `init`.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesViewModel.kt`
```kotlin
private val polling =
    flow {
        var wait = POLL_INTERVAL
        emit(Unit) // combine must not wait for the first refresh
        while (true) {
            delay(wait)
            wait =
                when (routeRepository.refreshStatuses()) {
                    is Outcome.Success -> {
                        recover()
                        POLL_INTERVAL
                    }

                    is Outcome.Failure -> {
                        minOf(wait * 2, LONGEST_POLL_INTERVAL)
```

When the server answers again, load what the failed refresh missed, without a spinner:

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesViewModel.kt`
```kotlin
private suspend fun recover() {
    if (input.value.error == null || input.value.isRefreshing) return
    if (routeRepository.refreshRoutes() is Outcome.Success) {
        input.update { it.copy(error = null, loads = it.loads + 1) }
    }
}
```

## Collecting effects
`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesScreen.kt`
```kotlin
CollectEffects(viewModel.effects) { effect ->
    when (effect) {
        is RoutesEffect.OpenProducts -> {
            onOpenProducts(effect.number)
        }

        // Launched: showSnackbar suspends until the message is gone, and the next effect must not wait.
        is RoutesEffect.ShowMessage -> {
            scope.launch { snackbarHostState.showSnackbar(effect.message.resolve(resources)) }
        }
    }
}
```

Report the language from a `SideEffect`:

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesScreen.kt`
```kotlin
val arabic = LocalConfiguration.current.locales[0].language == "ar"
SideEffect(arabic) { viewModel.onIntent(RoutesIntent.LanguageChanged(arabic)) }
```
