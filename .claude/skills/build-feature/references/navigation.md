# Navigation 3

## Keys
No `NavController` or route strings. A key is the destination and its ids. `Navigator.navigate(key)` pushes, `goBack()` pops. ViewModels send effects.

`core/navigation/src/main/kotlin/com/mohammeduzair/easypick/core/navigation/Keys.kt`
```kotlin
data object RoutesKey : NavKey

@Serializable
data class ProductsKey(
    val routeNumber: Int,
) : NavKey
```

## Entries
Each feature adds its entries to a Hilt set, so `:app` doesn't list screens.

`feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesNavigation.kt`
```kotlin
@Module
@InstallIn(ActivityRetainedComponent::class)
internal object RoutesNavigation {
    @Provides
    @IntoSet
    fun entries(): EntryBuilder =
        { navigator ->
            entry<RoutesKey> {
                RoutesRoute(onOpenProducts = { number -> navigator.navigate(ProductsKey(number)) })
            }
        }
}
```

## ViewModel with a key
Arguments arrive by assisted injection; `SavedStateHandle` doesn't contain the key.

`feature/picking/src/main/kotlin/com/mohammeduzair/easypick/feature/picking/ProductsViewModel.kt`
```kotlin
@HiltViewModel(assistedFactory = ProductsViewModel.Factory::class)
internal class ProductsViewModel
    @AssistedInject
    constructor(
        @Assisted private val routeNumber: Int,
        private val routes: RouteRepository,
        private val pickingRepository: PickingRepository,
        private val settingsRepository: SettingsRepository,
        private val visibleOrder: VisibleProductOrder,
    ) : MviViewModel<ProductsState, ProductsIntent, ProductsEffect>() {
```

`feature/picking/src/main/kotlin/com/mohammeduzair/easypick/feature/picking/ProductsNavigation.kt`
```kotlin
entry<ProductsKey> { key ->
    val viewModel =
        hiltViewModel<ProductsViewModel, ProductsViewModel.Factory>(
            creationCallback = { factory -> factory.create(key.routeNumber) },
        )
    ProductsRoute(
```

## Bottom sheet
Mark the entry; `:app` already installs the strategy, and the content creates no sheet of its own. No merged screen is a sheet yet, so the entry sample is from the reference build.

`core/navigation/src/main/kotlin/com/mohammeduzair/easypick/core/navigation/BottomSheetSceneStrategy.kt`
```kotlin
fun bottomSheet(): Map<String, Any> = metadata { put(BottomSheetKey, ModalBottomSheetProperties()) }
```

`.revamp/reference-build/feature/depots/src/main/kotlin/com/mohammeduzair/easypick/feature/depots/DepotsNavigation.kt`
```kotlin
entry<DepotActionsKey>(metadata = BottomSheetSceneStrategy.bottomSheet()) { key ->
    DepotActionsSheet(key.code, onClose = navigator::goBack)
}
```
