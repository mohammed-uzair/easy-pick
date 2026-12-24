package com.mohammeduzair.easypick

import com.mohammeduzair.easypick.core.analytics.AnalyticsEvent
import java.util.concurrent.atomic.AtomicInteger

/** Counts frames. Safe to fill from one thread and empty from another. */
internal class FrameCounter {
    private val total = AtomicInteger()
    private val janky = AtomicInteger()

    fun add(isJank: Boolean) {
        total.incrementAndGet()
        if (isJank) janky.incrementAndGet()
    }

    /** The counts since the last call, or null if no frame was added. */
    fun drain(): AnalyticsEvent.FramesRendered? {
        // Read in the opposite order of the writes, so janky never exceeds total.
        val jankyFrames = janky.getAndSet(0)
        val totalFrames = total.getAndSet(0)
        return if (totalFrames > 0) AnalyticsEvent.FramesRendered(totalFrames, jankyFrames) else null
    }
}
