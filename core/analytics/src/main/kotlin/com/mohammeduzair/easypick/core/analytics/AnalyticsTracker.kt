package com.mohammeduzair.easypick.core.analytics

import kotlinx.coroutines.flow.Flow

interface AnalyticsTracker {
    fun track(event: AnalyticsEvent)
}

interface CrashReporter {
    fun record(error: Throwable)
}

/** Whether the user allows data to leave the device. */
interface AnalyticsConsent {
    val granted: Flow<Boolean>
}
