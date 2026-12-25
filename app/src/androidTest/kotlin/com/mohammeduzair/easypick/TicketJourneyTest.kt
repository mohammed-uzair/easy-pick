package com.mohammeduzair.easypick

import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import com.mohammeduzair.easypick.core.ui.R as UiR
import com.mohammeduzair.easypick.feature.settings.R as SettingsR
import com.mohammeduzair.easypick.feature.tickets.R as TicketsR

// The first ticket the mock API creates.
private const val TICKET_NUMBER = "TCK-20261223-0001"

@HiltAndroidTest
internal class TicketJourneyTest {
    @get:Rule
    val journey = JourneyRule(this)

    @Test
    fun aTicketIsSentAfterARetry() {
        with(journey.robot) {
            skipOnboarding()
            click(text(R.string.tab_settings))
            scrollToAndClick(text(SettingsR.string.settings_report_problem))
            type(text(TicketsR.string.ticket_description), "The route list stays empty.")
            journey.server.offline = true
            scrollToAndClick(text(TicketsR.string.ticket_send))
            waitFor(text(UiR.string.error_offline))
            journey.server.offline = false
            scrollToAndClick(text(TicketsR.string.ticket_retry))
            waitFor(text(TicketsR.string.ticket_created_title))
            waitFor(text(TicketsR.string.ticket_created_message, TICKET_NUMBER))
            click(text(TicketsR.string.ticket_done))
            waitUntilGone(text(TicketsR.string.ticket_created_title))
            waitFor(text(SettingsR.string.settings_report_problem))
        }
    }
}
