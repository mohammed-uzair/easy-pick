package com.mohammeduzair.easypick.feature.settings

import androidx.compose.ui.unit.LayoutDirection
import com.mohammeduzair.easypick.core.testing.ScreenshotTest
import org.junit.Test
import org.robolectric.annotation.Config

/** Tall, so that the whole page is in the image. */
@Config(qualifiers = "w411dp-h1600dp-xhdpi")
class SettingsScreenshotTest : ScreenshotTest() {
    private fun settings(
        name: String,
        state: SettingsState,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) = capture(name, fontScale, layoutDirection) { SettingsScreen(state, version = "2.0.0", onIntent = {}) }

    @Test
    fun loading() = settings("loading", SettingsSamples.loading)

    @Test
    fun content() = settings("content", SettingsSamples.content)

    @Test
    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    fun wide() = settings("content_wide", SettingsSamples.content)

    @Test
    fun chosen() = settings("chosen", SettingsSamples.chosen)

    @Test
    fun invalidDepot() = settings("invalid_depot", SettingsSamples.invalidDepot)

    @Test
    fun largeText() = settings("content_large_text", SettingsSamples.content, fontScale = 1.5f)

    @Test
    @Config(qualifiers = "+ar")
    fun arabic() = settings("content_arabic", SettingsSamples.content, layoutDirection = LayoutDirection.Rtl)

    @Test
    @Config(qualifiers = "+h2800dp")
    fun scale2() = settings("content_scale2", SettingsSamples.content, fontScale = 2f)

    @Test
    @Config(qualifiers = "+ar-h2800dp")
    fun scale2Arabic() = settings("content_scale2_arabic", SettingsSamples.content, fontScale = 2f, LayoutDirection.Rtl)

    @Test
    fun licences() = capture("licences") { LicencesScreen(onBack = {}) }
}
