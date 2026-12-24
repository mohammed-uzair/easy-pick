package com.mohammeduzair.easypick

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohammeduzair.easypick.core.analytics.AnalyticsEvent
import com.mohammeduzair.easypick.core.analytics.AnalyticsTracker
import com.mohammeduzair.easypick.core.model.ThemeSetting
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

// The scrims behind a three button navigation bar, as the platform draws them by default.
private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject lateinit var entryBuilders: Set<@JvmSuppressWildcards EntryBuilder>

    @Inject lateinit var analyticsTracker: AnalyticsTracker

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Here and not in the Application, which also starts for background work. A rotation doesn't count.
        if (savedInstanceState == null) analyticsTracker.track(AnalyticsEvent.AppOpened)
        splashScreen.setKeepOnScreenCondition { viewModel.settings.value == null }
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            settings?.let { shown ->
                val darkTheme =
                    when (shown.theme) {
                        ThemeSetting.SYSTEM -> isSystemInDarkTheme()
                        ThemeSetting.LIGHT -> false
                        ThemeSetting.DARK -> true
                    }
                // The chosen theme decides the colour of the bar icons, not the one of the system.
                SideEffect(darkTheme) { styleSystemBars(darkTheme) }
                EasyPickApp(entryBuilders, shown.onboardingCompleted, darkTheme = darkTheme)
            }
        }
    }

    private fun styleSystemBars(darkTheme: Boolean) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
            navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { darkTheme },
        )
    }
}
