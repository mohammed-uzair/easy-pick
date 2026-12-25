package com.mohammeduzair.easypick

import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import com.mohammeduzair.easypick.core.ui.R as UiR

@HiltAndroidTest
internal class SecondSubmitJourneyTest {
    @get:Rule
    val journey = JourneyRule(this)

    @Test
    fun aPartlyServedRouteCanBeOpenedAndSubmittedAgain() {
        with(journey.robot) {
            claimRouteAndPickThreeProducts()
            finishRoute()
            runQueuedWork(SUBMIT_WORK)
            seeRoutePartiallyServed()

            claimRoute(UiR.string.status_partial)
            seePickedCount(3)
            pickFourthProduct()
            seePickedCount(4)
            val firstSubmit = workIds(SUBMIT_WORK)
            finishRoute()
            waitForNewWork(SUBMIT_WORK, firstSubmit)
            runQueuedWork(SUBMIT_WORK)
            seeRoutePartiallyServed()
        }
    }
}
