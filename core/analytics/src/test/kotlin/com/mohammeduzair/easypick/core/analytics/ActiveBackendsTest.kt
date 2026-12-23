package com.mohammeduzair.easypick.core.analytics

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ActiveBackendsTest {
    private val firebase = FakeBackend()
    private val mixpanel = FakeBackend()
    private var usedToken: String? = null

    private fun backends(
        firebaseConfigured: Boolean,
        token: String,
    ) = activeBackends(firebaseConfigured, token, { firebase }) {
        usedToken = it
        mixpanel
    }

    @Test
    fun `without any service only the log is active`() {
        val result = backends(firebaseConfigured = false, token = "")

        assertThat(result).hasSize(1)
        assertThat(result.single()).isInstanceOf(LogBackend::class.java)
    }

    @Test
    fun `a blank token does not activate Mixpanel`() {
        assertThat(backends(firebaseConfigured = false, token = "  ")).hasSize(1)
        assertThat(usedToken).isNull()
    }

    @Test
    fun `a configured Firebase joins the log`() {
        val result = backends(firebaseConfigured = true, token = "")

        assertThat(result.first()).isInstanceOf(LogBackend::class.java)
        assertThat(result.drop(1)).containsExactly(firebase)
    }

    @Test
    fun `a token activates Mixpanel`() {
        val result = backends(firebaseConfigured = false, token = "test-token")

        assertThat(result.drop(1)).containsExactly(mixpanel)
        assertThat(usedToken).isEqualTo("test-token")
    }

    @Test
    fun `both services can be active together`() {
        val result = backends(firebaseConfigured = true, token = "test-token")

        assertThat(result.drop(1)).containsExactly(firebase, mixpanel).inOrder()
    }
}
