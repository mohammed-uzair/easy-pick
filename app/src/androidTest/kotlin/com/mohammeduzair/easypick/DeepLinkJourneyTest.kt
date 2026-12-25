package com.mohammeduzair.easypick

import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import com.mohammeduzair.easypick.feature.picking.R as PickingR
import com.mohammeduzair.easypick.feature.routes.R as RoutesR

@HiltAndroidTest
internal class DeepLinkJourneyTest {
    @get:Rule
    val journey = JourneyRule(this, startLink = "easypick://routes/$ROUTE")

    @Test
    fun aRouteLinkOpensTheClaimQuestionAfterOnboarding() {
        with(journey.robot) {
            skipOnboarding()
            waitFor(text(RoutesR.string.routes_claim_message, ROUTE))
            click(text(RoutesR.string.routes_claim_confirm))
            waitFor(text(PickingR.string.products_title, ROUTE))
        }
    }
}
