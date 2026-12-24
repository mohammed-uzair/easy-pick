package com.mohammeduzair.easypick.core.analytics

import com.mixpanel.android.mpmetrics.MixpanelAPI

private const val CONTROL_VARIANT = "control"

/** The SDK is not even created before the first consent, so it can collect nothing until then. */
internal class MixpanelBackend(
    private val profile: () -> Map<String, Any> = { emptyMap() },
    private val create: () -> MixpanelAPI,
) : TrackerBackend {
    @Volatile
    private var mixpanel: MixpanelAPI? = null

    override fun setEnabled(enabled: Boolean) {
        if (enabled) {
            val instance = mixpanel ?: create().also { mixpanel = it }
            instance.optInTracking()
            // Opting out drops the flags and opting in does not fetch them again.
            instance.flags.loadFlags()
        } else {
            mixpanel?.deleteProfileAndOptOut()
        }
    }

    // Opting out stops every later flush, so the deletion has to be sent first.
    private fun MixpanelAPI.deleteProfileAndOptOut() {
        people.deleteUser()
        flush()
        optOutTracking()
    }

    override fun send(
        name: String,
        params: Map<String, Any>,
    ) {
        mixpanel?.trackMap(name, params)
    }

    // Answers from the flags already loaded and never waits for the network.
    override fun variant(flagKey: String): String? =
        mixpanel?.flags?.getVariantValueSync(flagKey, CONTROL_VARIANT) as? String

    // The SDK makes this id up at random and drops it on opt-out.
    override fun installId(): String? = mixpanel?.anonymousId

    override fun identify(installId: String) {
        val instance = mixpanel ?: return
        instance.identify(installId)
        instance.people.setMap(profile() + ("install_id" to installId))
    }
}
