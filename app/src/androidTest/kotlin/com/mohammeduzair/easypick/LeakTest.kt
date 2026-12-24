package com.mohammeduzair.easypick

import dagger.hilt.android.testing.HiltAndroidTest
import leakcanary.DetectLeaksAfterTestSuccess
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain

@HiltAndroidTest
internal class LeakTest {
    private val journey = JourneyRule(this)

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(DetectLeaksAfterTestSuccess()).around(journey)

    @Test
    fun pickingARouteAndRecreatingTheAppLeaksNothing() {
        with(journey.robot) {
            claimRouteAndPickThreeProducts()
            journey.recreate()
            finishRoute()
        }
    }
}
