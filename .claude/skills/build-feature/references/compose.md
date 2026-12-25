# Screen, tokens, insets, accessibility, previews

## Contents
- Choosing what to show
- Insets
- Banner over content
- List and rows
- Search and filter
- Dialogs
- Tokens
- Text and numbers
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
LazyColumn(Modifier.fillMaxHeight().readableWidth()) {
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

## Text and numbers
Every string is added to `values/` and `values-ar/` in the same change, with the words of `docs/arabic-glossary.md`, the same placeholders and all six Arabic plural forms.

Numbers reach a string as `%s` from the helpers in `core/designsystem/src/main/kotlin/com/mohammeduzair/easypick/core/designsystem/Numbers.kt`: `formattedNumber` for amounts, `formattedId` for route, product, depot and ticket numbers, `formattedDate` for dates. No `%d` and no `toString()` in visible text, or one screen shows two sets of digits. A plural takes the raw number only to choose the form. Typed digits go through `asciiDigits()` before they are read.

## Accessibility
Titles are headings, a progress indicator without text is described, colour is never the only signal. Use `start` and `end`, and let text wrap at large sizes: no fixed height around text. A row is one node whose description holds all its parts. Touch targets are at least `EasyPickTheme.spacing.touchTarget`. Live regions are polite and only for text that changes while the user stays, never on rows. Everything works with a keyboard: Tab, Enter, Escape.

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
