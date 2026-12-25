package com.mohammeduzair.easypick

import dagger.hilt.android.testing.HiltAndroidTest
import leakcanary.DetectLeaksAfterTestSuccess
import leakcanary.LeakCanary
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import shark.LibraryLeakReferenceMatcher
import shark.ReferencePattern.InstanceFieldPattern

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

    companion object {
        /**
         * Android 37 keeps a finished activity reachable until a delayed message of its frame tracker runs.
         * A library leak is reported but does not fail the test.
         */
        @BeforeClass
        @JvmStatic
        fun ignoreFrameTrackerTimeout() {
            val frameTrackerContext =
                LibraryLeakReferenceMatcher(
                    pattern =
                        InstanceFieldPattern(
                            className = "com.android.internal.jank.InteractionJankMonitor\$Configuration",
                            fieldName = "mContext",
                        ),
                    description = "The frame tracker's delayed timeout holds the activity it measured.",
                )
            LeakCanary.config =
                LeakCanary.config.copy(
                    referenceMatchers = LeakCanary.config.referenceMatchers + frameTrackerContext,
                )
        }
    }
}
