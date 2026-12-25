package com.mohammeduzair.easypick

import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
internal class RecreateJourneyTest {
    @get:Rule
    val journey = JourneyRule(this)

    @Test
    fun picksSurviveARecreatedActivity() {
        with(journey.robot) {
            claimRouteAndPickThreeProducts()
            journey.recreate()
            seePickedCount(3)
            finishRoute()
            runQueuedWork(SUBMIT_WORK)
            seeRoutePartiallyServed()
        }
    }
}
