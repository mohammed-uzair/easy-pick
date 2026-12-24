package com.mohammeduzair.easypick

import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
internal class PickRouteOfflineJourneyTest {
    @get:Rule
    val journey = JourneyRule(this)

    @Test
    fun routeFinishedOfflineIsSentWhenTheServerAnswersAgain() {
        with(journey.robot) {
            claimRouteAndPickThreeProducts()
            journey.server.offline = true
            finishRoute()
            seeRouteWaitingToSync()
            runQueuedWorkExpectingRetry(SUBMIT_WORK)
            seeRouteWaitingToSync()
            journey.server.offline = false
            runQueuedWork(SUBMIT_WORK)
            seeRoutePartiallyServed()
        }
    }
}
