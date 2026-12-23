package com.mohammeduzair.easypick.feature.depots

import androidx.compose.material3.Surface
import androidx.compose.ui.unit.LayoutDirection
import com.mohammeduzair.easypick.core.testing.ScreenshotTest
import org.junit.Test
import org.robolectric.annotation.Config

class DepotsScreenshotTest : ScreenshotTest() {
    private fun list(
        name: String,
        state: DepotsState,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) = capture(name, fontScale, layoutDirection) { DepotsScreen(state, onIntent = {}) }

    @Test
    fun loading() = list("loading", DepotsSamples.loading)

    @Test
    fun content() = list("content", DepotsSamples.content)

    @Test
    fun `no match`() = list("no_match", DepotsSamples.noMatch)

    @Test
    fun empty() = list("empty", DepotsSamples.empty)

    @Test
    fun `content with a failed refresh`() = list("stale_content", DepotsSamples.staleContent)

    @Test
    fun failed() = list("failed", DepotsSamples.failed)

    @Test
    fun `large text`() = list("content_large_text", DepotsSamples.staleContent, fontScale = 1.5f)

    @Test
    @Config(qualifiers = "+ar")
    fun arabic() = list("content_arabic", DepotsSamples.staleContent, layoutDirection = LayoutDirection.Rtl)

    @Test
    fun detail() = capture("detail") { DepotDetailScreen(DepotDetailState("101", "North Gate"), onIntent = {}) }

    @Test
    fun actions() = capture("actions_sheet") { Surface { DepotActionsSheet("101", onClose = {}) } }
}
