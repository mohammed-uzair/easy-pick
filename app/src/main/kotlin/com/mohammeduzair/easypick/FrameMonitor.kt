package com.mohammeduzair.easypick

import android.view.Window
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.metrics.performance.JankStats
import com.mohammeduzair.easypick.core.analytics.AnalyticsTracker

/**
 * Counts the frames of [window] while its activity is resumed and reports them when it stops.
 * Create it once the window has its views.
 */
internal class FrameMonitor(
    window: Window,
    private val analyticsTracker: AnalyticsTracker,
) : DefaultLifecycleObserver {
    private val counter = FrameCounter()

    // The listener runs off the main thread, so it only counts.
    private val jankStats = JankStats.createAndTrack(window) { frame -> counter.add(frame.isJank) }

    override fun onResume(owner: LifecycleOwner) {
        jankStats.isTrackingEnabled = true
    }

    override fun onPause(owner: LifecycleOwner) {
        jankStats.isTrackingEnabled = false
    }

    override fun onStop(owner: LifecycleOwner) {
        counter.drain()?.let(analyticsTracker::track)
    }
}
