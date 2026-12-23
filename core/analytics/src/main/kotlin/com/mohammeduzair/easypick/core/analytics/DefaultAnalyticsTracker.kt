package com.mohammeduzair.easypick.core.analytics

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

internal class DefaultAnalyticsTracker(
    private val backends: List<TrackerBackend>,
    consent: AnalyticsConsent,
    scope: CoroutineScope,
) : AnalyticsTracker {
    private val onDevice = backends.filterIsInstance<LogBackend>()

    /** False until the stored choice has been read. */
    @Volatile
    var consentGiven = false
        private set

    init {
        scope.launch { consent.granted.distinctUntilChanged().collect(::onConsent) }
    }

    override fun track(event: AnalyticsEvent) {
        val targets = if (consentGiven) backends else onDevice
        targets.forEach { it.send(event.eventName, event.params) }
    }

    private fun onConsent(granted: Boolean) {
        // Stop sending before switching a backend off, and switch it on before sending to it.
        if (!granted) consentGiven = false
        backends.forEach { it.setEnabled(granted) }
        consentGiven = granted
    }
}
