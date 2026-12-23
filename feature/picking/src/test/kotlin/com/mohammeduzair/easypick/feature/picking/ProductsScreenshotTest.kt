package com.mohammeduzair.easypick.feature.picking

import androidx.compose.ui.unit.LayoutDirection
import com.mohammeduzair.easypick.core.testing.ScreenshotTest
import org.junit.Test
import org.robolectric.annotation.Config

class ProductsScreenshotTest : ScreenshotTest() {
    private fun products(
        name: String,
        state: ProductsState,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) = capture(name, fontScale, layoutDirection) { ProductsScreen(state, onIntent = {}) }

    @Test
    fun loading() = products("loading", ProductsSamples.loading)

    @Test
    fun content() = products("content", ProductsSamples.content)

    @Test
    fun noMatch() = products("no_match", ProductsSamples.noMatch)

    @Test
    fun empty() = products("empty", ProductsSamples.empty)

    @Test
    fun offline() = products("offline", ProductsSamples.offline)

    @Test
    fun failed() = products("failed", ProductsSamples.failed)

    @Test
    fun waiting() = products("waiting", ProductsSamples.waiting)

    @Test
    fun notSent() = products("not_sent", ProductsSamples.notSent)

    @Test
    fun largeText() = products("content_large_text", ProductsSamples.notSent, fontScale = 1.5f)

    @Test
    @Config(qualifiers = "+ar")
    fun arabic() = products("content_arabic", ProductsSamples.arabicNotSent, layoutDirection = LayoutDirection.Rtl)
}
