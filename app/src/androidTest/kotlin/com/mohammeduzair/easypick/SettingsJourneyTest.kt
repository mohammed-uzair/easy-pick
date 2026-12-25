package com.mohammeduzair.easypick

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import java.util.Locale
import com.mohammeduzair.easypick.feature.settings.R as SettingsR

@HiltAndroidTest
internal class SettingsJourneyTest {
    @get:Rule
    val journey = JourneyRule(this)

    @Test
    fun choosingArabicChangesTheAppLanguage() {
        with(journey.robot) {
            skipOnboarding()
            click(text(R.string.tab_settings))
            scrollToAndClick(text(SettingsR.string.settings_language_arabic))
            listOf(R.string.tab_home, R.string.tab_routes, R.string.tab_statistics, R.string.tab_settings)
                .forEach { waitFor(arabicText(it)) }
        }
    }
}

/** Read from the resources, so the expected words are written in one place only. */
private fun arabicText(
    @StringRes id: Int,
): String {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val configuration = Configuration(context.resources.configuration)
    configuration.setLocale(Locale.forLanguageTag("ar"))
    return context.createConfigurationContext(configuration).getString(id)
}
