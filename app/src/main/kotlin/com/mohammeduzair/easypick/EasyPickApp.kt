package com.mohammeduzair.easypick

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.SheetDragHandle
import com.mohammeduzair.easypick.core.navigation.BottomSheetSceneStrategy
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.HomeKey
import com.mohammeduzair.easypick.core.navigation.NavigationState
import com.mohammeduzair.easypick.core.navigation.Navigator
import com.mohammeduzair.easypick.core.navigation.OnboardingKey
import com.mohammeduzair.easypick.core.navigation.RoutesKey
import com.mohammeduzair.easypick.core.navigation.SettingsKey
import com.mohammeduzair.easypick.core.navigation.StatisticsKey
import com.mohammeduzair.easypick.core.navigation.rememberNavigationState

private enum class Tab(
    val key: NavKey,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
) {
    HOME(HomeKey, R.string.tab_home, R.drawable.ic_tab_home),
    ROUTES(RoutesKey, R.string.tab_routes, R.drawable.ic_tab_routes),
    STATISTICS(StatisticsKey, R.string.tab_statistics, R.drawable.ic_tab_statistics),
    SETTINGS(SettingsKey, R.string.tab_settings, R.drawable.ic_tab_settings),
}

private val TopLevelKeys: Set<NavKey> = Tab.entries.map { it.key }.toSet()

/** A link that has arrived and is not open yet. [onConsume] is called once it is. */
internal class WaitingLink(
    val target: DeepLinkTarget,
    val onConsume: () -> Unit,
)

/** Onboarding until it is completed, then the shell. */
@Composable
internal fun EasyPickApp(
    entryBuilders: Set<EntryBuilder>,
    onboardingCompleted: Boolean,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = isSystemInDarkTheme(),
    link: WaitingLink? = null,
) {
    EasyPickTheme(darkTheme) {
        val state = rememberNavigationState(HomeKey, TopLevelKeys)
        val navigator = remember(state) { Navigator(state) }
        val entries =
            entryProvider {
                entryBuilders.forEach { builder -> builder(navigator) }
            }
        if (onboardingCompleted) {
            SideEffect(link?.target) {
                link?.let {
                    navigator.openStack(it.target.stack)
                    it.onConsume()
                }
            }
            Shell(state, navigator, entries, modifier)
        } else {
            Onboarding(entries, modifier)
        }
    }
}

/** Has a back stack of its own, so back leaves the app and nothing returns here once it is completed. */
@Composable
private fun Onboarding(
    entries: (NavKey) -> NavEntry<NavKey>,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxSize()) {
        NavDisplay(
            entries =
                rememberDecoratedNavEntries(
                    backStack = rememberNavBackStack(OnboardingKey),
                    entryDecorators =
                        listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator(),
                        ),
                    entryProvider = entries,
                ),
            onBack = {},
        )
    }
}

/** The four tabs, each with its own back stack, around the current destination. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun Shell(
    state: NavigationState,
    navigator: Navigator,
    entries: (NavKey) -> NavEntry<NavKey>,
    modifier: Modifier = Modifier,
) {
    val onTab = state.backStacks.getValue(state.topLevelKey).lastOrNull() in TopLevelKeys
    val barType = NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(currentWindowAdaptiveInfoV2())

    // The default indicator is too faint against the bar to show which tab is chosen.
    val indicator = MaterialTheme.colorScheme.primary
    val onIndicator = MaterialTheme.colorScheme.onPrimary
    val itemColors =
        NavigationSuiteDefaults.itemColors(
            navigationBarItemColors =
                NavigationBarItemDefaults.colors(indicatorColor = indicator, selectedIconColor = onIndicator),
            navigationRailItemColors =
                NavigationRailItemDefaults.colors(indicatorColor = indicator, selectedIconColor = onIndicator),
        )

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            Tab.entries.forEach { tab ->
                item(
                    selected = tab.key == state.topLevelKey,
                    onClick = { navigator.navigate(tab.key) },
                    icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                    label = { TabLabel(stringResource(tab.label)) },
                    colors = itemColors,
                )
            }
        },
        modifier = modifier,
        layoutType = if (onTab) barType else NavigationSuiteType.None,
    ) {
        NavDisplay(
            entries = state.toEntries(entries),
            sceneStrategies =
                listOf(
                    remember { DialogSceneStrategy() },
                    // Gives up when only one pane fits, which leaves the sheet to the next one.
                    rememberListDetailSceneStrategy(),
                    remember { BottomSheetSceneStrategy { SheetDragHandle() } },
                ),
            onBack = navigator::goBack,
        )
    }
}

/** A long name shrinks at large font sizes instead of breaking inside the word. */
@Composable
private fun TabLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    val size = LocalTextStyle.current.fontSize
    Text(
        text = text,
        modifier = modifier,
        autoSize = TextAutoSize.StepBased(minFontSize = size * 0.5f, maxFontSize = size),
        softWrap = false,
        maxLines = 1,
    )
}
