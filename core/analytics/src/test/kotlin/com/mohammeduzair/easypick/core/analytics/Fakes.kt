package com.mohammeduzair.easypick.core.analytics

import timber.log.Timber

internal class FakeBackend : TrackerBackend {
    var enabled: Boolean? = null
        private set
    val sent = mutableListOf<String>()

    override fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    override fun send(
        name: String,
        params: Map<String, Any>,
    ) {
        sent += name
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
