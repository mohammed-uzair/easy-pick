package com.mohammeduzair.easypick.feature.statistics

import androidx.compose.ui.unit.LayoutDirection
import com.mohammeduzair.easypick.core.testing.ScreenshotTest
import org.junit.Test
import org.robolectric.annotation.Config

class StatisticsScreenshotTest : ScreenshotTest() {
    private fun screen(
        name: String,
        state: StatisticsState,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) = capture(name, fontScale, layoutDirection) { StatisticsScreen(state, onIntent = {}) }

    @Test
    fun loading() = screen("loading", StatisticsSamples.loading)

    @Test
    fun content() = screen("content", StatisticsSamples.content)

    @Test
    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    fun wide() = screen("content_wide", StatisticsSamples.content)

    @Test
    fun `stale content`() = screen("content_stale", StatisticsSamples.staleContent)

    @Test
    fun `single day`() = screen("content_single_day", StatisticsSamples.singleDay)

    @Test
    fun empty() = screen("empty", StatisticsSamples.empty)

    @Test
    fun failed() = screen("failed", StatisticsSamples.failed)

    @Test
    fun `large text`() = screen("content_large_text", StatisticsSamples.staleContent, fontScale = 1.5f)

    @Test
    @Config(qualifiers = "+ar")
    fun arabic() = screen("content_arabic", StatisticsSamples.content, layoutDirection = LayoutDirection.Rtl)

    @Test
    fun `marked day`() =
        capture("chart_marked") {
            LineChart(StatisticsSamples.days, StatisticsSamples.content.total, initialSelected = 4)
        }
}
