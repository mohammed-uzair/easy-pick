package com.mohammeduzair.easypick

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import com.mohammeduzair.easypick.core.analytics.AnalyticsEvent
import com.mohammeduzair.easypick.core.analytics.AnalyticsTracker
import com.mohammeduzair.easypick.core.model.ThemeSetting
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

// The scrims behind a three button navigation bar, as the platform draws them by default.
private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

// Any app can send a link, and an accepted one is saved with the state of the activity.
private const val MAX_LINK_LENGTH = 2000

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject lateinit var entryBuilders: Set<@JvmSuppressWildcards EntryBuilder>

    @Inject lateinit var analyticsTracker: AnalyticsTracker

    private val viewModel: MainViewModel by viewModels()

    // Any app can start this activity, and its extras would become the defaults of every SavedStateHandle.
    override val defaultViewModelCreationExtras: CreationExtras
        get() =
            MutableCreationExtras(super.defaultViewModelCreationExtras).apply { set(DEFAULT_ARGS_KEY, Bundle()) }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Here and not in the Application, which also starts for background work. A rotation doesn't count.
        if (savedInstanceState == null) analyticsTracker.track(AnalyticsEvent.AppOpened)
        // A recreated activity still has the intent of its first start.
        if (savedInstanceState == null) handleLink(intent)
        splashScreen.setKeepOnScreenCondition { viewModel.settings.value == null }
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val pendingLink by viewModel.pendingLink.collectAsStateWithLifecycle()
            settings?.let { shown ->
                val darkTheme =
                    when (shown.theme) {
                        ThemeSetting.SYSTEM -> isSystemInDarkTheme()
                        ThemeSetting.LIGHT -> false
                        ThemeSetting.DARK -> true
                    }
                // The chosen theme decides the colour of the bar icons, not the one of the system.
                SideEffect(darkTheme) { styleSystemBars(darkTheme) }
                val linkTarget = pendingLink?.let { deepLinkTarget(it.toUri()) }
                EasyPickApp(
                    entryBuilders,
                    shown.onboardingCompleted,
                    darkTheme = darkTheme,
                    link =
                        linkTarget?.let { target ->
                            WaitingLink(target) { viewModel.consumeLink(target.routeNumber) }
                        },
                )
            }
        }
        // After setContent: frame tracking needs the views of the window.
        lifecycle.addObserver(FrameMonitor(window, analyticsTracker))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLink(intent)
    }

    private fun handleLink(intent: Intent) {
        linkToOpen(intent)?.let { viewModel.openLink(it.toString()) }
    }

    private fun styleSystemBars(darkTheme: Boolean) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
            navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { darkTheme },
        )
    }
}

/** Null if [intent] asks for no link that the app opens. */
internal fun linkToOpen(intent: Intent): Uri? {
    if (intent.action != Intent.ACTION_VIEW) return null
    // Reopening from recents repeats the intent that started the task.
    if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
    return intent.data?.takeIf { it.toString().length <= MAX_LINK_LENGTH && deepLinkTarget(it) != null }
}
