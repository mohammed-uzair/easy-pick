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
    private val remote = backends - onDevice.toSet()
    private val lock = Any()

    /** Events that wait for the stored choice before they may leave the device. Null once it is read. */
    private var held: MutableList<AnalyticsEvent>? = mutableListOf()

    /** False until the stored choice has been read. */
    @Volatile
    var consentGiven = false
        private set

    init {
        scope.launch { consent.granted.distinctUntilChanged().collect(::onConsent) }
    }

    override fun track(event: AnalyticsEvent) {
        synchronized(lock) {
            held?.add(event)
            send(event, if (consentGiven) backends else onDevice)
        }
    }

    private fun onConsent(granted: Boolean) {
        // Stop sending before switching a backend off, and switch it on before sending to it.
        if (!granted) consentGiven = false
        backends.forEach { it.setEnabled(granted) }
        synchronized(lock) {
            consentGiven = granted
            if (granted) held?.forEach { send(it, remote) }
            held = null
        }
    }

    private fun send(
        event: AnalyticsEvent,
        targets: List<TrackerBackend>,
    ) {
        targets.forEach { it.send(event.eventName, event.params) }
    }
}
