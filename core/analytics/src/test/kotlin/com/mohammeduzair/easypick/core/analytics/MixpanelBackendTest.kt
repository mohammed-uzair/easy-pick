package com.mohammeduzair.easypick.core.analytics

import com.google.common.truth.Truth.assertThat
import com.mixpanel.android.mpmetrics.MixpanelAPI
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import org.junit.Test

class MixpanelBackendTest {
    private val mixpanel = mockk<MixpanelAPI>(relaxed = true)
    private var created = 0
    private val backend =
        MixpanelBackend {
            created++
            mixpanel
        }

    @Test
    fun `the SDK is not created before consent`() {
        backend.setEnabled(false)
        backend.send("app_opened", emptyMap())

        assertThat(created).isEqualTo(0)
    }

    @Test
    fun `consent creates the SDK once and follows each change`() {
        backend.setEnabled(true)
        backend.send("app_opened", emptyMap())
        backend.setEnabled(false)
        backend.setEnabled(true)

        assertThat(created).isEqualTo(1)
        verifyOrder {
            mixpanel.optInTracking()
            mixpanel.trackMap("app_opened", emptyMap())
            mixpanel.optOutTracking()
            mixpanel.optInTracking()
        }
        verify(exactly = 1) { mixpanel.optOutTracking() }
    }
}
