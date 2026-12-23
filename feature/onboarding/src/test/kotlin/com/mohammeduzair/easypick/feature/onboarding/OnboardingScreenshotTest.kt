package com.mohammeduzair.easypick.feature.onboarding

import androidx.compose.ui.unit.LayoutDirection
import com.mohammeduzair.easypick.core.testing.ScreenshotTest
import org.junit.Test
import org.robolectric.annotation.Config

class OnboardingScreenshotTest : ScreenshotTest() {
    private fun onboarding(
        name: String,
        state: OnboardingState,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) = capture(name, fontScale, layoutDirection) { OnboardingScreen(state, onIntent = {}) }

    @Test
    fun routes() = onboarding("routes", OnboardingSamples.first)

    @Test
    fun scan() = onboarding("scan", OnboardingSamples.scan)

    @Test
    fun offline() = onboarding("offline", OnboardingSamples.offline)

    @Test
    fun paper() = onboarding("paper", OnboardingSamples.last)

    @Test
    fun largeText() = onboarding("large_text", OnboardingSamples.offline, fontScale = 1.5f)

    @Test
    @Config(qualifiers = "+ar")
    fun arabic() = onboarding("arabic", OnboardingSamples.first, layoutDirection = LayoutDirection.Rtl)
}
