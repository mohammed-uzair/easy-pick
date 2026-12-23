# Screen, tokens, insets, accessibility, previews

## Contents
- Choosing what to show
- Insets
- Banner over content
- List and rows
- Search and filter
- Dialogs
- Tokens
- Accessibility
- Samples and previews

## Choosing what to show
`XScreen(state, onIntent)` is stateless apart from UI objects. Content wins over an error; the full-screen error appears only without content.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesScreen.kt`
```kotlin
val error = state.error
when {
    state.isLoading -> {
        LoadingState(stringResource(R.string.routes_loading), content)
    }

    state.totalCount > 0 -> {
        RoutesContent(state, onIntent, innerPadding.calculateTopPadding(), content)
    }

    error != null -> {
```

## Insets
The app draws edge to edge. Consume the `Scaffold` padding and add `imePadding()`.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesScreen.kt`
```kotlin
val content =
    Modifier
        .fillMaxSize()
        .padding(sides)
        .consumeWindowInsets(innerPadding)
```

## Banner over content
`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesContent.kt`
```kotlin
state.error?.let { error ->
    OfflineBanner(
        text = error.toUiText().asString(),
        actionLabel = stringResource(R.string.routes_retry),
        onAction = { onIntent(RoutesIntent.RetryClicked) },
    )
}
```

## List and rows
Stable keys, and clicks that ignore a tap during a transition.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesContent.kt`
```kotlin
LazyColumn(Modifier.fillMaxSize()) {
    items(state.routes, key = { it.number }) { route ->
        RouteRow(route, isClaiming = route.number == state.claimingRoute, onIntent = onIntent)
    }
}
```

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesContent.kt`
```kotlin
// dropUnlessResumed ignores a tap that arrives while the next screen is already sliding in.
val onClick = dropUnlessResumed { onIntent(RoutesIntent.RouteClicked(route.number)) }
```

## Search and filter
`SearchField` owns its text; pass it the query and `SearchActions`. `FilterSheet` comes from `:core:ui`.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesContent.kt`
```kotlin
SearchField(
    query = state.query,
    actions =
        SearchActions(
            onQueryChange = { onIntent(RoutesIntent.SearchChanged(it)) },
            onSubmit = { focus.clearFocus() },
        ),
    label = stringResource(R.string.routes_search),
    modifier = Modifier.weight(1f),
)
```

## Dialogs
A dialog is state (`dialog: XDialog?`), drawn by the screen with `EasyPickDialog`, closed by an intent.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesDialogs.kt`
```kotlin
EasyPickDialog(
    text = dialog.text(),
    onConfirm = {
        if (dialog is RoutesDialog.ConfirmClaim) {
            onIntent(RoutesIntent.ClaimConfirmed(dialog.number))
        } else {
            dismiss()
        }
    },
    onDismiss = dismiss,
    modifier = modifier,
)
```

## Tokens
Spacing from `EasyPickTheme.spacing`, colours from `MaterialTheme.colorScheme`, statuses with `StatusChip` from `:core:ui`, error text with `error.toUiText().asString()`. No raw `dp`, no hex colour.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesContent.kt`
```kotlin
FlowRow(
    modifier = modifier.padding(top = EasyPickTheme.spacing.extraSmall),
    horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
    itemVerticalAlignment = Alignment.CenterVertically,
) {
```

## Accessibility
Titles are headings, a progress indicator without text is described, colour is never the only signal. Use `start` and `end`, and let text wrap at large sizes.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesContent.kt`
```kotlin
.semantics {
    heading()
    contentDescription = title
},
```

## Samples and previews
One sample per state, in `XSamples.kt`, shared by previews and screenshot tests.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesSamples.kt`
```kotlin
val loading = RoutesState()
val content =
    RoutesState(isLoading = false, routes = routes, servedCount = 1, servingCount = 1, totalCount = 4)
val noMatch =
```

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesScreen.kt`
```kotlin
@PreviewLightDark
@Composable
private fun RoutesScreenPreview(
    @PreviewParameter(RoutesStateProvider::class) state: RoutesState,
) {
    EasyPickTheme { RoutesScreen(state, onIntent = {}) }
}
```
