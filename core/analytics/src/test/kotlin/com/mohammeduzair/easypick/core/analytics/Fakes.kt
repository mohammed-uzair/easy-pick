package com.mohammeduzair.easypick.core.analytics

import timber.log.Timber

internal class FakeBackend : TrackerBackend {
    var enabled: Boolean? = null
        private set
    val sent = mutableListOf<String>()
    var assigned: String? = null
    var reads = 0
        private set

    override fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    override fun send(
        name: String,
        params: Map<String, Any>,
    ) {
        sent += name
    }

    override fun variant(flagKey: String): String? {
        reads++
        return assigned
    }
}

internal class RecordingTree : Timber.Tree() {
    val messages = mutableListOf<String>()

    override fun log(
        priority: Int,
        tag: String?,
        message: String,
        t: Throwable?,
    ) {
        messages += message
    }
}
