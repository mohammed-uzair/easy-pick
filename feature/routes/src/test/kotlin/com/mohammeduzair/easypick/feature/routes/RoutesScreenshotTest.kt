package com.mohammeduzair.easypick.feature.routes

import androidx.compose.ui.unit.LayoutDirection
import com.mohammeduzair.easypick.core.testing.ScreenshotTest
import org.junit.Test
import org.robolectric.annotation.Config

class RoutesScreenshotTest : ScreenshotTest() {
    private fun routes(
        name: String,
        state: RoutesState,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) = capture(name, fontScale, layoutDirection) { RoutesScreen(state, onIntent = {}) }

    @Test
    fun loading() = routes("loading", RoutesSamples.loading)

    @Test
    fun content() = routes("content", RoutesSamples.content)

    @Test
    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    fun wide() = routes("content_wide", RoutesSamples.content)

    @Test
    fun noMatch() = routes("no_match", RoutesSamples.noMatch)

    @Test
    fun empty() = routes("empty", RoutesSamples.empty)

    @Test
    fun offline() = routes("offline", RoutesSamples.offline)

    @Test
    fun failed() = routes("failed", RoutesSamples.failed)

    @Test
    fun largeText() = routes("content_large_text", RoutesSamples.offline, fontScale = 1.5f)

    @Test
    fun scale2() = routes("content_scale2", RoutesSamples.offline, fontScale = 2f)

    @Test
    @Config(qualifiers = "+ar")
    fun scale2Arabic() =
        routes("content_scale2_arabic", RoutesSamples.arabic, fontScale = 2f, layoutDirection = LayoutDirection.Rtl)

    @Test
    @Config(qualifiers = "+ar")
    fun arabic() = routes("content_arabic", RoutesSamples.arabic, layoutDirection = LayoutDirection.Rtl)
}
