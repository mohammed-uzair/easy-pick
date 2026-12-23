package com.mohammeduzair.easypick.core.analytics

internal interface TrackerBackend {
    fun setEnabled(enabled: Boolean)

    fun send(
        name: String,
        params: Map<String, Any>,
    )
}

/** The log is always there; the others only when this build is configured for them. */
internal fun activeBackends(
    firebaseConfigured: Boolean,
    mixpanelToken: String,
    firebase: () -> TrackerBackend,
    mixpanel: (token: String) -> TrackerBackend,
): List<TrackerBackend> =
    listOfNotNull(
        LogBackend(),
        if (firebaseConfigured) firebase() else null,
        if (mixpanelToken.isNotBlank()) mixpanel(mixpanelToken) else null,
    )
