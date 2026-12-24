package com.mohammeduzair.easypick.feature.home

import androidx.compose.ui.unit.LayoutDirection
import com.mohammeduzair.easypick.core.testing.ScreenshotTest
import org.junit.Test
import org.robolectric.annotation.Config

class HomeScreenshotTest : ScreenshotTest() {
    private fun home(
        name: String,
        state: HomeState,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) = capture(name, fontScale, layoutDirection) { HomeScreen(state, onIntent = {}) }

    @Test
    fun loading() = home("loading", HomeSamples.loading)

    @Test
    fun content() = home("content", HomeSamples.continuing)

    @Test
    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    fun wide() = home("content_wide", HomeSamples.continuing)

    @Test
    fun waiting() = home("waiting", HomeSamples.waiting)

    @Test
    fun offline() = home("offline", HomeSamples.offline)

    @Test
    fun empty() = home("empty", HomeSamples.empty)

    @Test
    fun largeText() = home("content_large_text", HomeSamples.waiting, fontScale = 1.5f)

    @Test
    fun scale2() = home("content_scale2", HomeSamples.waiting, fontScale = 2f)

    @Test
    @Config(qualifiers = "+ar")
    fun scale2Arabic() =
        home("content_scale2_arabic", HomeSamples.waiting, fontScale = 2f, layoutDirection = LayoutDirection.Rtl)

    @Test
    @Config(qualifiers = "+ar")
    fun arabic() = home("content_arabic", HomeSamples.waiting, layoutDirection = LayoutDirection.Rtl)
}
