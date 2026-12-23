package com.mohammeduzair.easypick.core.analytics

import timber.log.Timber

/** [remote] is null when this build has no crash reporting service. */
internal class DefaultCrashReporter(
    private val remote: ((Throwable) -> Unit)?,
    private val consentGiven: () -> Boolean,
) : CrashReporter {
    override fun record(error: Throwable) {
        if (remote != null && consentGiven()) remote.invoke(error) else Timber.e(error, "Recorded error")
    }
}
