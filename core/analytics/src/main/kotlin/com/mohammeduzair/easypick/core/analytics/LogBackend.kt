package com.mohammeduzair.easypick.core.analytics

import timber.log.Timber

/** Writes events to the device log. Nothing leaves the device, so it needs no consent. */
internal class LogBackend : TrackerBackend {
    override fun setEnabled(enabled: Boolean) = Unit

    override fun send(
        name: String,
        params: Map<String, Any>,
    ) {
        Timber.d("Event %s %s", name, params)
    }
}
