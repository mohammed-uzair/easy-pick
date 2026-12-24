package com.mohammeduzair.easypick.core.analytics

internal interface TrackerBackend {
    fun setEnabled(enabled: Boolean)

    fun send(
        name: String,
        params: Map<String, Any>,
    )

    /** The variant this backend assigns for [flagKey], or null when it assigns none. */
    fun variant(flagKey: String): String? = null

    /** The random id of this install, when this backend has one. */
    fun installId(): String? = null

    fun identify(installId: String) = Unit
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
