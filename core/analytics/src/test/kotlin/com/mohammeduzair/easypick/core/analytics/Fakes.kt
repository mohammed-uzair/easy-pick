package com.mohammeduzair.easypick.core.analytics

import timber.log.Timber

internal class FakeBackend : TrackerBackend {
    var enabled: Boolean? = null
        private set
    val sent = mutableListOf<String>()
    var assigned: String? = null
    var reads = 0
        private set
    var id: String? = null
    val identified = mutableListOf<String>()

    /** Identify and send calls, in the order they came. */
    val calls = mutableListOf<String>()

    override fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    override fun send(
        name: String,
        params: Map<String, Any>,
    ) {
        sent += name
        calls += name
    }

    override fun variant(flagKey: String): String? {
        reads++
        return assigned
    }

    override fun installId(): String? = id

    override fun identify(installId: String) {
        identified += installId
        calls += "identify $installId"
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
