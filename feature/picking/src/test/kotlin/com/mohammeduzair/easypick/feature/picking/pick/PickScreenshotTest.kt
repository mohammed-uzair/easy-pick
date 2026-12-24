package com.mohammeduzair.easypick.feature.picking.pick

import androidx.compose.ui.unit.LayoutDirection
import com.mohammeduzair.easypick.core.testing.ScreenshotTest
import org.junit.Test
import org.robolectric.annotation.Config

class PickScreenshotTest : ScreenshotTest() {
    private fun pick(
        name: String,
        state: PickState,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) = capture(name, fontScale, layoutDirection) { PickScreen(state, onIntent = {}) }

    @Test
    fun content() = pick("pick_content", PickSamples.content)

    @Test
    fun untouched() = pick("pick_untouched", PickSamples.untouched)

    @Test
    fun fillTarget() = pick("pick_fill_target", PickSamples.fillTarget)

    @Test
    @Config(qualifiers = "+ar")
    fun fillTargetArabic() =
        pick("pick_fill_target_arabic", PickSamples.fillTarget, layoutDirection = LayoutDirection.Rtl)

    @Test
    fun invalidUnits() = pick("pick_invalid_units", PickSamples.invalidUnits)

    @Test
    fun locked() = pick("pick_locked", PickSamples.locked)

    @Test
    fun largeText() = pick("pick_large_text", PickSamples.content, fontScale = 1.5f)

    @Test
    fun scale2() = pick("pick_scale2", PickSamples.content, fontScale = 2f)

    @Test
    @Config(qualifiers = "+ar")
    fun scale2Arabic() = pick("pick_scale2_arabic", PickSamples.content, 2f, LayoutDirection.Rtl)

    @Test
    @Config(qualifiers = "+ar")
    fun arabic() = pick("pick_arabic", PickSamples.content, layoutDirection = LayoutDirection.Rtl)
}
