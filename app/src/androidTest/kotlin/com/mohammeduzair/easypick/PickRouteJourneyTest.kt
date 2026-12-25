package com.mohammeduzair.easypick

import com.mohammeduzair.easypick.core.testclock.TEST_NOW
import com.mohammeduzair.easypick.core.testclock.TEST_ZONE
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.datetime.toLocalDateTime
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
internal class PickRouteJourneyTest {
    @get:Rule
    val journey = JourneyRule(this)

    @Test
    fun pickedRouteIsSentAndShownAsPartiallyServed() {
        with(journey.robot) {
            claimRouteAndPickThreeProducts()
            finishRoute()
            seeRouteWaitingToSync()
            runQueuedWork(SUBMIT_WORK)
            seeRoutePartiallyServed()
            click(text(R.string.tab_home))
            waitFor(fullDate(TEST_NOW.toLocalDateTime(TEST_ZONE).date))
        }
    }
}
