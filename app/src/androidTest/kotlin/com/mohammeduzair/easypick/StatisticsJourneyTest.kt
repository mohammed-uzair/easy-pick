package com.mohammeduzair.easypick

import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import com.mohammeduzair.easypick.feature.statistics.R as StatisticsR

// The sheets of the mock API's last 30 and last 7 days with data.
private const val TOTAL_30_DAYS = "64,929"
private const val TOTAL_7_DAYS = "19,940"

@HiltAndroidTest
internal class StatisticsJourneyTest {
    @get:Rule
    val journey = JourneyRule(this)

    @Test
    fun theTotalFollowsTheChosenRange() {
        with(journey.robot) {
            skipOnboarding()
            click(text(R.string.tab_statistics))
            waitFor(TOTAL_30_DAYS)
            click(plural(StatisticsR.plurals.statistics_days, 7, "7"))
            waitFor(TOTAL_7_DAYS)
        }
    }

    @Test
    fun statisticsLoadAfterARetry() {
        with(journey.robot) {
            journey.server.offline = true
            skipOnboarding()
            click(text(R.string.tab_statistics))
            waitFor(text(StatisticsR.string.statistics_failed))
            journey.server.offline = false
            click(text(StatisticsR.string.statistics_retry))
            waitFor(TOTAL_30_DAYS)
        }
    }
}
