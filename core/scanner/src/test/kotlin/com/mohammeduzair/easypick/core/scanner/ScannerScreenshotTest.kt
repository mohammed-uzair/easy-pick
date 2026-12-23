package com.mohammeduzair.easypick.core.scanner

import androidx.compose.ui.unit.LayoutDirection
import com.mohammeduzair.easypick.core.testing.ScreenshotTest
import org.junit.Test
import org.robolectric.annotation.Config

class ScannerScreenshotTest : ScreenshotTest() {
    @Test
    fun scanning() = captureState("scanning", ScannerSamples.scanning)

    @Test
    fun explain() = captureState("explain", ScannerSamples.explain)

    @Test
    fun ask() = captureState("ask", ScannerSamples.ask)

    @Test
    fun denied() = captureState("denied", ScannerSamples.denied)

    @Test
    fun noCamera() = captureState("no_camera", ScannerSamples.noCamera)

    @Test
    fun largeText() =
        capture("denied_large_text", fontScale = 2f) { ScannerContent(ScannerSamples.denied, onAction = {}) }

    @Test
    @Config(qualifiers = "+ar")
    fun arabic() =
        capture("scanning_arabic", layoutDirection = LayoutDirection.Rtl) {
            ScannerContent(ScannerSamples.scanning, onAction = {})
        }

    private fun captureState(
        name: String,
        state: ScannerState,
    ) = capture(name) { ScannerContent(state, onAction = {}) }
}
