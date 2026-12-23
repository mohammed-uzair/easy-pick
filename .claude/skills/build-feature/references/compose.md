# Screen, tokens, insets, accessibility, previews

## Contents
- Choosing what to show
- Insets
- Tokens
- List and keys
- Search field
- Accessibility
- Right to left and large text
- Samples and previews

## Choosing what to show
`XScreen(state, onIntent)` is stateless apart from UI objects (snackbar host, text field). Order the branches so that content wins over an error: the full-screen error appears only without content.

`feature/depots/src/main/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsScreen.kt`
```kotlin
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Title(stringResource(R.string.depots_title)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val content =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        val error = state.error
        when {
            state.isLoading -> {
                Loading(content)
            }

            state.totalCount > 0 -> {
                DepotList(state, onIntent, content)
            }

            error != null -> {
                Message(
                    text = stringResource(error.messageRes()),
                    action = stringResource(R.string.depots_retry),
                    onAction = { onIntent(DepotsIntent.RetryClicked) },
                    modifier = content,
                )
            }

            else -> {
                Message(
                    text = stringResource(R.string.depots_empty),
                    action = stringResource(R.string.depots_refresh),
                    onAction = { onIntent(DepotsIntent.RefreshRequested) },
                    modifier = content,
                )
            }
        }
    }
}

@Composable
internal fun Title(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, modifier.semantics { heading() })
}

@Composable
private fun Loading(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.depots_loading)
    Box(modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.semantics { contentDescription = description })
    }
}
```

The `content` modifier in that block is where insets are handled.

## Insets
The app draws edge to edge. Take `innerPadding` from `Scaffold`, pass it to `consumeWindowInsets` so that nothing below adds it again, then `imePadding()` so the keyboard doesn't cover the end of a list. Bottom sheets handle the navigation bar themselves.

## Tokens
- Spacing: `EasyPickTheme.spacing.small` and `.medium`. A new step is added in `:core:designsystem`, not as a raw `dp` in a feature.
- Colours: `MaterialTheme.colorScheme.*`; status colours from `EasyPickTheme.status`, each a `StatusStyle` with `container` and `content` (the reference has `done`; the app adds `open`, `inProgress`, `partial` and an icon). Put a colour on a `Surface` so that the text colour follows.

## List and keys
`LazyColumn` items always have a stable `key` from the data, so rows keep their state when the list is filtered. A clickable row uses the `ListItem` overload with `onClick`, which also sets the button role.

`feature/depots/src/main/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsScreen.kt`
```kotlin
@Composable
private fun DepotRow(
    depot: Depot,
    isSelecting: Boolean,
    onIntent: (DepotsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // dropUnlessResumed ignores a tap that arrives while the next screen is already sliding in.
    val onClick = dropUnlessResumed { onIntent(DepotsIntent.DepotClicked(depot.code)) }
    ListItem(
        onClick = onClick,
        modifier = modifier,
        supportingContent = { Text(stringResource(R.string.depots_code, depot.code)) },
        trailingContent = if (isSelecting) ({ CircularProgressIndicator() }) else null,
    ) { Text(depot.name) }
}
```

## Search field
`feature/depots/src/main/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsScreen.kt`
```kotlin
/**
 * The field owns its text. Feeding it from the ViewModel's flow would lose characters while typing,
 * because the new state arrives after the next key press.
 */
@Composable
private fun SearchField(
    initialQuery: String,
    onIntent: (DepotsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textState = rememberTextFieldState(initialQuery)
    val currentOnIntent by rememberUpdatedState(onIntent)
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }.collect { currentOnIntent(DepotsIntent.SearchChanged(it)) }
    }
    OutlinedTextField(
        state = textState,
        modifier = modifier.fillMaxWidth().padding(horizontal = EasyPickTheme.spacing.medium),
        label = { Text(stringResource(R.string.depots_search)) },
        lineLimits = TextFieldLineLimits.SingleLine,
    )
}
```

## Accessibility
- A screen or sheet title is a heading.
- A progress indicator without text gets a `contentDescription`.
- A message that appears by itself is a live region.
- Colour is never the only signal: add text or an icon.

`feature/depots/src/main/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsScreen.kt`
```kotlin
@Composable
private fun ErrorBanner(
    error: AppError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = modifier.fillMaxWidth().padding(top = EasyPickTheme.spacing.small),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = EasyPickTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(error.messageRes()),
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            )
            TextButton(onClick = onRetry) { Text(stringResource(R.string.depots_retry)) }
        }
    }
}
```

## Right to left and large text
Use `start` and `end`, never left and right. Give text the remaining width (`Modifier.weight(1f)`) so it wraps at large font sizes. Full-screen messages scroll. Placeholders in strings are positional (`%1$s`).

## Samples and previews
One sample per state, shared by previews and screenshot tests, so both always show the same set. Previews are private and use `@PreviewLightDark`.

`feature/depots/src/main/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsScreen.kt`
```kotlin
/** One state per thing the screen can look like. Previews and screenshot tests both use them. */
internal object DepotsSamples {
    private val depots = persistentListOf(Depot("101", "North Gate"), Depot("210", "Harbour"))

    val loading = DepotsState()
    val content = DepotsState(depots = depots, totalCount = 2, isLoading = false)
    val noMatch = DepotsState(totalCount = 2, query = "zz", isLoading = false)
    val empty = DepotsState(isLoading = false)
    val staleContent = content.copy(error = AppError.Offline)
    val failed = DepotsState(isLoading = false, error = AppError.ServerFailure)
}

private class DepotsStateProvider : PreviewParameterProvider<DepotsState> {
    override val values =
        with(DepotsSamples) { sequenceOf(loading, content, noMatch, empty, staleContent, failed) }
}

@PreviewLightDark
@Composable
private fun DepotsScreenPreview(
    @PreviewParameter(DepotsStateProvider::class) state: DepotsState,
) {
    EasyPickTheme { DepotsScreen(state, onIntent = {}) }
}
```
