package com.mohammeduzair.easypick

import dagger.hilt.android.testing.HiltAndroidTest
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
        }
    }
}
