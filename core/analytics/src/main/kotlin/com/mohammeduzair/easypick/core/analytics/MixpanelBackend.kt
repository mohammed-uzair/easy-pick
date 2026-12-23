package com.mohammeduzair.easypick.core.analytics

import com.mixpanel.android.mpmetrics.MixpanelAPI

/** The SDK is not even created before the first consent, so it can collect nothing until then. */
internal class MixpanelBackend(
    private val create: () -> MixpanelAPI,
) : TrackerBackend {
    private var mixpanel: MixpanelAPI? = null

    override fun setEnabled(enabled: Boolean) {
        if (enabled) {
            (mixpanel ?: create().also { mixpanel = it }).optInTracking()
        } else {
            mixpanel?.optOutTracking()
        }
    }

    override fun send(
        name: String,
        params: Map<String, Any>,
    ) {
        mixpanel?.trackMap(name, params)
    }
}
