package com.mohammeduzair.easypick.core.analytics

import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

internal class FirebaseBackend(
    private val analytics: FirebaseAnalytics,
    private val crashlytics: FirebaseCrashlytics,
) : TrackerBackend {
    override fun setEnabled(enabled: Boolean) {
        analytics.setAnalyticsCollectionEnabled(enabled)
        crashlytics.setCrashlyticsCollectionEnabled(enabled)
    }

    override fun send(
        name: String,
        params: Map<String, Any>,
    ) {
        analytics.logEvent(name, params.toBundle())
    }

    private fun Map<String, Any>.toBundle() =
        Bundle().also { bundle ->
            forEach { (key, value) ->
                when (value) {
                    is Int -> bundle.putLong(key, value.toLong())
                    else -> bundle.putString(key, value.toString())
                }
            }
        }
}
