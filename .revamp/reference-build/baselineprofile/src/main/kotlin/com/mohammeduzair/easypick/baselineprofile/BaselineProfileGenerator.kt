package com.mohammeduzair.easypick.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test

class BaselineProfileGenerator {
    @get:Rule val rule = BaselineProfileRule()

    @Test
    fun startup() =
        rule.collect(packageName = targetAppId(), includeInStartupProfile = true) {
            pressHome()
            startActivityAndWait()
        }

    private fun targetAppId(): String =
        requireNotNull(InstrumentationRegistry.getArguments().getString("targetAppId")) {
            "targetAppId is not set. Run this through the baselineProfile Gradle task."
        }
}
