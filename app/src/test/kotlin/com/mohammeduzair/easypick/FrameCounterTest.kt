package com.mohammeduzair.easypick

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.analytics.AnalyticsEvent
import org.junit.Test

class FrameCounterTest {
    private val counter = FrameCounter()

    @Test
    fun `counts all frames and the janky ones`() {
        counter.add(isJank = false)
        counter.add(isJank = true)
        counter.add(isJank = false)

        assertThat(counter.drain()).isEqualTo(AnalyticsEvent.FramesRendered(total = 3, janky = 1))
    }

    @Test
    fun `reports nothing without a frame`() {
        assertThat(counter.drain()).isNull()
    }

    @Test
    fun `starts again after reporting`() {
        counter.add(isJank = true)
        counter.drain()

        assertThat(counter.drain()).isNull()
        counter.add(isJank = false)
        assertThat(counter.drain()).isEqualTo(AnalyticsEvent.FramesRendered(total = 1, janky = 0))
    }
}
