package com.mohammeduzair.easypick

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import java.util.Locale
import com.mohammeduzair.easypick.core.ui.R as UiR
import com.mohammeduzair.easypick.feature.routes.R as RoutesR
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

    @Test
    fun changingTheDepotAsksBeforeUnsentPicksAreDeleted() {
        with(journey.robot) {
            claimRouteAndPickThreeProducts()
            journey.server.offline = true
            finishRoute()
            seeRouteWaitingToSync()
            journey.server.offline = false

            click(text(R.string.tab_settings))
            type(text(SettingsR.string.settings_depot_code), "202")
            submitField(text(SettingsR.string.settings_depot_code))
            waitFor(text(SettingsR.string.settings_discard_title))
            click(text(SettingsR.string.settings_discard_confirm))

            // No tap on refresh or retry: the list loads by itself, and the server knows depot 101 only.
            click(text(R.string.tab_routes))
            waitFor(text(RoutesR.string.routes_failed_title))
            waitFor(text(UiR.string.error_depot_not_found))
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
