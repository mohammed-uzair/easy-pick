package com.mohammeduzair.easypick

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.BackStackMatchResult
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.invoke
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.navigation.BottomSheetSceneStrategy
import com.mohammeduzair.easypick.core.navigation.DepotsKey
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.Navigator
import com.mohammeduzair.easypick.core.navigation.rememberNavigationState
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.components.ActivityComponent
import dagger.multibindings.Multibinds
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object SettingsKey : NavKey

private val TopLevel =
    linkedMapOf<NavKey, Int>(DepotsKey to R.string.tab_depots, SettingsKey to R.string.tab_settings)

/** Allows an app in which no feature contributes a deep link. */
@Module
@InstallIn(ActivityComponent::class)
internal interface DeepLinkModule {
    @Multibinds
    fun deepLinkMatchers(): Set<@JvmSuppressWildcards DeepLinkMatcher<*, *>>
}

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject lateinit var entryBuilders: Set<@JvmSuppressWildcards EntryBuilder>

    @Inject lateinit var deepLinkMatchers: Set<@JvmSuppressWildcards DeepLinkMatcher<*, *>>

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val deepLink = if (savedInstanceState == null) resolveDeepLink(intent) else emptyList()
        setContent { EasyPickTheme { EasyPickRoot(entryBuilders, deepLink) } }
    }

    private fun resolveDeepLink(intent: Intent): List<NavKey> {
        if (intent.data == null) return emptyList()
        val request = DeepLinkRequest(intent)
        return when (val match = deepLinkMatchers.mapNotNull { it.match(request) }.maxOrNull()) {
            null -> emptyList()
            is BackStackMatchResult<*, *> -> match.backStack.filterIsInstance<NavKey>()
            else -> listOfNotNull(match.key as? NavKey)
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun EasyPickRoot(
    entryBuilders: Set<EntryBuilder>,
    deepLink: List<NavKey>,
) {
    val state = rememberNavigationState(DepotsKey, TopLevel.keys)
    val navigator = remember(state) { Navigator(state) }
    SideEffect(deepLink) { deepLink.forEach(navigator::navigate) }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            TopLevel.forEach { (key, labelRes) ->
                item(
                    selected = key == state.topLevelKey,
                    onClick = { navigator.navigate(key) },
                    icon = { Text(stringResource(labelRes).take(1)) },
                    label = { Text(stringResource(labelRes)) },
                )
            }
        },
    ) {
        NavDisplay(
            entries =
                state.toEntries(
                    entryProvider {
                        entryBuilders.forEach { builder -> builder(navigator) }
                        entry<SettingsKey> { Text(stringResource(R.string.tab_settings)) }
                    },
                ),
            sceneStrategies =
                listOf(
                    remember { DialogSceneStrategy() },
                    remember { BottomSheetSceneStrategy() },
                    rememberListDetailSceneStrategy(),
                ),
            onBack = navigator::goBack,
        )
    }
}
