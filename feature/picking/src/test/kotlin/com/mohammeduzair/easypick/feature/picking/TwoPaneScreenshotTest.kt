package com.mohammeduzair.easypick.feature.picking

import androidx.compose.ui.unit.LayoutDirection
import com.mohammeduzair.easypick.core.testing.ScreenshotTest
import com.mohammeduzair.easypick.feature.picking.pick.PickSamples
import com.mohammeduzair.easypick.feature.picking.pick.PickScreen
import org.junit.Test
import org.robolectric.annotation.Config

class TwoPaneScreenshotTest : ScreenshotTest() {
    @Test
    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    fun twoPanes() =
        capture("two_panes") {
            ProductsAndPick { PickScreen(PickSamples.content, onIntent = {}) }
        }

    @Test
    @Config(qualifiers = "+ar-w1280dp-h800dp-mdpi")
    fun twoPanesArabic() =
        capture("two_panes_arabic", layoutDirection = LayoutDirection.Rtl) {
            ProductsAndPick(ProductsSamples.arabicContent) { PickScreen(PickSamples.content, onIntent = {}) }
        }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    fun twoPanesScale2() =
        capture("two_panes_scale2", fontScale = 2f) {
            ProductsAndPick { PickScreen(PickSamples.content, onIntent = {}) }
        }

    @Test
    @Config(qualifiers = "+ar-w1280dp-h800dp-mdpi")
    fun twoPanesScale2Arabic() =
        capture("two_panes_scale2_arabic", fontScale = 2f, layoutDirection = LayoutDirection.Rtl) {
            ProductsAndPick(ProductsSamples.arabicContent) { PickScreen(PickSamples.content, onIntent = {}) }
        }
}
