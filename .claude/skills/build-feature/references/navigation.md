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
    fun entries(pending: PendingRouteLink): EntryBuilder =
        { navigator ->
            entry<RoutesKey> {
                val viewModel = hiltViewModel<RoutesViewModel>()
                ScanResultEffect(ScanPurpose.ROUTE) { code -> viewModel.onIntent(RoutesIntent.CodeScanned(code)) }
                // ...
                RoutesRoute(
                    onOpenProducts = { number -> navigator.navigate(ProductsKey(number)) },
                    onOpenScanner = { navigator.navigate(ScannerKey(ScanPurpose.ROUTE)) },
                    viewModel = viewModel,
                )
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
        repositories: ProductsRepositories,
        private val visibleOrder: VisibleProductOrder,
        private val feedback: FeedbackPlayer,
        private val tracker: AnalyticsTracker,
        private val savedState: SavedStateHandle,
    ) : MviViewModel<ProductsState, ProductsIntent, ProductsEffect>() {
```

`feature/picking/src/main/kotlin/com/mohammeduzair/easypick/feature/picking/ProductsNavigation.kt`
```kotlin
) { key ->
    val viewModel =
        hiltViewModel<ProductsViewModel, ProductsViewModel.Factory>(
            creationCallback = { factory -> factory.create(key.routeNumber) },
        )
    ProductsRoute(
```

## Bottom sheet
Mark the entry; `:app` already installs the strategy, and the content creates no sheet of its own. `detailPane()` shows the same entry beside the list on a wide screen.

`core/navigation/src/main/kotlin/com/mohammeduzair/easypick/core/navigation/BottomSheetSceneStrategy.kt`
```kotlin
fun bottomSheet(): Map<String, Any> = metadata { put(BottomSheetKey, ModalBottomSheetProperties()) }
```

`feature/picking/src/main/kotlin/com/mohammeduzair/easypick/feature/picking/pick/PickNavigation.kt`
```kotlin
entry<PickKey>(
    // One view model per route, so that another product doesn't start the sheet anew.
    clazzContentKey = { key -> "pick_${key.routeNumber}" },
    metadata = detailPane() + BottomSheetSceneStrategy.bottomSheet(),
) { key ->
```
