# Navigation 3

## Contents
- Keys
- Entries
- ViewModel with a key
- Bottom sheet
- What `:app` does

There is no `NavController`, `NavHost` or route string. A key is the destination and its arguments; `Navigator.navigate(key)` pushes it and `Navigator.goBack()` pops it. ViewModels never navigate: they send an effect.

## Keys
In `:core:navigation`, `@Serializable`, so the back stack survives process death.

`core/navigation/src/main/kotlin/com/mohammeduzair/easypick/core/navigation/Keys.kt`
```kotlin
@Serializable
data object DepotsKey : NavKey

@Serializable
data class DepotKey(
    val code: String,
) : NavKey

/** Shown as a bottom sheet over the depot it belongs to. */
@Serializable
data class DepotActionsKey(
    val code: String,
) : NavKey
```

## Entries
Each feature adds its entries to a Hilt set, so `:app` doesn't list screens.

`feature/depots/src/main/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsNavigation.kt`
```kotlin
@Module
@InstallIn(ActivityRetainedComponent::class)
internal object DepotsNavigation {
    @Provides
    @IntoSet
    fun entries(): EntryBuilder =
        { navigator ->
            entry<DepotsKey> {
                DepotsRoute(onOpenDetail = { code -> navigator.navigate(DepotKey(code)) })
            }
            entry<DepotKey> { key ->
                val viewModel =
                    hiltViewModel<DepotDetailViewModel, DepotDetailViewModel.Factory>(
                        creationCallback = { factory -> factory.create(key) },
                    )
                val state by viewModel.state.collectAsStateWithLifecycle()
                CollectEffects(viewModel.effects) { effect ->
                    when (effect) {
                        is DepotDetailEffect.OpenActions -> navigator.navigate(DepotActionsKey(effect.code))
                    }
                }
                DepotDetailScreen(state, viewModel::onIntent)
            }
            entry<DepotActionsKey>(metadata = BottomSheetSceneStrategy.bottomSheet()) { key ->
                DepotActionsSheet(key.code, onClose = navigator::goBack)
            }
        }
}
```

## ViewModel with a key
A destination with arguments gets them through assisted injection, as the `DepotKey` entry above does. `SavedStateHandle` doesn't contain the key.

`feature/depots/src/main/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsViewModel.kt`
```kotlin
@HiltViewModel(assistedFactory = DepotDetailViewModel.Factory::class)
internal class DepotDetailViewModel
    @AssistedInject
    constructor(
        @Assisted private val key: DepotKey,
        repository: DepotRepository,
    ) : MviViewModel<DepotDetailState, DepotDetailIntent, DepotDetailEffect>() {
        override val state: StateFlow<DepotDetailState> =
            repository.depots
                .map { depots ->
                    DepotDetailState(key.code, depots.firstOrNull { it.code == key.code }?.name.orEmpty())
                }.asState(DepotDetailState(code = key.code))

        override fun onIntent(intent: DepotDetailIntent) {
            when (intent) {
                DepotDetailIntent.ActionsClicked -> sendEffect(DepotDetailEffect.OpenActions(key.code))
            }
        }

        @AssistedFactory
        interface Factory {
            fun create(key: DepotKey): DepotDetailViewModel
        }
    }
```

`hiltViewModel` is imported from `androidx.hilt.lifecycle.viewmodel.compose`. The ViewModel is scoped to its entry and cleared when the entry leaves the stack.

## Bottom sheet
Mark the entry with `metadata = BottomSheetSceneStrategy.bottomSheet()`, as the `DepotActionsKey` entry does. The strategy (in `:core:navigation`, installed in `:app`) draws the `ModalBottomSheet`; the content is a plain column and must not create a sheet of its own. Closing is `navigator.goBack()`.

`feature/depots/src/main/kotlin/com/mohammeduzair/easypick/feature/depots/DepotDetailScreen.kt`
```kotlin
@Composable
internal fun DepotActionsSheet(
    code: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(EasyPickTheme.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.medium),
    ) {
        Title(stringResource(R.string.depots_actions_title, code))
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.depots_close))
        }
    }
}
```

## What `:app` does
`MainActivity` injects `Set<EntryBuilder>`, keeps one back stack per tab and passes the scene strategies to `NavDisplay`. A feature task doesn't edit it, except to add a tab or change the start key when the card says so.
