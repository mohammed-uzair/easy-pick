package com.mohammeduzair.easypick.feature.tickets

import androidx.compose.ui.unit.LayoutDirection
import com.mohammeduzair.easypick.core.testing.ScreenshotTest
import org.junit.Test
import org.robolectric.annotation.Config

class TicketScreenshotTest : ScreenshotTest() {
    private fun ticket(
        name: String,
        state: TicketState,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) = capture(name, fontScale, layoutDirection) { TicketScreen(state, onIntent = {}) }

    @Test
    fun empty() = ticket("empty", TicketSamples.empty)

    @Test
    fun filled() = ticket("filled", TicketSamples.filled)

    @Test
    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    fun wide() = ticket("filled_wide", TicketSamples.filled)

    @Test
    fun full() = ticket("full", TicketSamples.full)

    @Test
    fun sending() = ticket("sending", TicketSamples.sending)

    @Test
    fun failed() = ticket("failed", TicketSamples.failed)

    @Test
    fun largeText() = ticket("filled_large_text", TicketSamples.failed, fontScale = 1.5f)

    @Test
    @Config(qualifiers = "+ar")
    fun arabic() {
        val state = TicketSamples.failed.copy(description = "قائمة المسارات تغطي حقل البحث عند تكبير النص.")
        ticket("filled_arabic", state, layoutDirection = LayoutDirection.Rtl)
    }
}
