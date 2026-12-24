package com.mohammeduzair.easypick.feature.routes

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEventBus
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.navigation.ScanPurpose
import com.mohammeduzair.easypick.core.navigation.ScanResultEffect
import com.mohammeduzair.easypick.core.navigation.resultKey
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], application = Application::class)
class ScanDeliveryTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a scanned code arrives once, also when the screen comes back again`() {
        val bus = ResultEventBus()
        val received = mutableListOf<String>()
        var shown by mutableStateOf(false)
        composeRule.setContent {
            CompositionLocalProvider(LocalResultEventBus provides bus) {
                if (shown) ScanResultEffect(ScanPurpose.ROUTE) { received += it }
            }
        }
        // The scanner covers the list while it sends.
        composeRule.runOnIdle { bus.sendResult(ScanPurpose.ROUTE.resultKey, "140") }

        shown = true
        composeRule.waitForIdle()
        assertThat(received).containsExactly("140")

        shown = false
        composeRule.waitForIdle()
        shown = true
        composeRule.waitForIdle()
        assertThat(received).containsExactly("140")
    }
}
