package com.mohammeduzair.easypick.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import org.junit.Rule
import org.junit.Test

class BaselineProfileGenerator {
    @get:Rule val rule = BaselineProfileRule()

    @Test
    fun startup() =
        rule.collect(packageName = targetAppId(), includeInStartupProfile = true) {
            pressHome()
            // Most starts are a returning user's, so the profiled one comes after onboarding.
            skipOnboarding()
            killProcess()
            pressHome()
            startActivityAndWait()
        }

    /** Left out of the startup profile, which is for the code a start needs. */
    @Test
    fun pickingJourney() =
        holdingRoute { claim ->
            rule.collect(packageName = targetAppId()) {
                pressHome()
                skipOnboarding()
                openRoutes()
                scrollList()
                claim()
                openPickSheet()
            }
        }
}
