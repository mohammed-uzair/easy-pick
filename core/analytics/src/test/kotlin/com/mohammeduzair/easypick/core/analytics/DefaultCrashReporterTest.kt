package com.mohammeduzair.easypick.core.analytics

import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import timber.log.Timber

class DefaultCrashReporterTest {
    private val log = RecordingTree()
    private val reported = mutableListOf<Throwable>()
    private val error = IllegalStateException("boom")

    @Before
    fun plantLog() = Timber.plant(log)

    @After
    fun uprootLog() = Timber.uproot(log)

    @Test
    fun `with consent the error goes to the service`() {
        DefaultCrashReporter(reported::add) { true }.record(error)

        assertThat(reported).containsExactly(error)
        assertThat(log.messages).isEmpty()
    }

    @Test
    fun `without consent the error stays in the log`() {
        DefaultCrashReporter(reported::add) { false }.record(error)

        assertThat(reported).isEmpty()
        assertThat(log.messages).hasSize(1)
    }

    @Test
    fun `without a service the error stays in the log`() {
        DefaultCrashReporter(remote = null) { true }.record(error)

        assertThat(log.messages).hasSize(1)
    }
}
