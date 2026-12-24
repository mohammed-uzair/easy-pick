package com.mohammeduzair.easypick.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import org.junit.Rule
import org.junit.Test

private const val ROUTE = 140

class BaselineProfileGenerator {
    @get:Rule val rule = BaselineProfileRule()

    @Test
    fun startup() =
        rule.collect(packageName = targetAppId(), includeInStartupProfile = true) {
            pressHome()
            startActivityAndWait()
        }

    /** Left out of the startup profile, which is for the code a start needs. */
    @Test
    fun pickingJourney() =
        rule.collect(packageName = targetAppId()) {
            pressHome()
            skipOnboarding()
            openRoutes()
            scrollList()
            claimRoute(ROUTE)
            openPickSheet()
        }
}
