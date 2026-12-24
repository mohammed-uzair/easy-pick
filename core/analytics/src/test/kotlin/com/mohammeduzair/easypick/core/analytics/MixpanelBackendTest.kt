package com.mohammeduzair.easypick.core.analytics

import com.google.common.truth.Truth.assertThat
import com.mixpanel.android.mpmetrics.MixpanelAPI
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import org.junit.Before
import org.junit.Test

class MixpanelBackendTest {
    private val mixpanel = mockk<MixpanelAPI>(relaxed = true)
    private val flags = mockk<MixpanelAPI.Flags>(relaxed = true)
    private val people = mockk<MixpanelAPI.People>(relaxed = true)
    private var created = 0
    private val backend =
        MixpanelBackend(profile = { mapOf("build_type" to "debug", "app_language" to "en-GB") }) {
            created++
            mixpanel
        }

    @Before
    fun answerSdk() {
        every { mixpanel.flags } returns flags
        every { mixpanel.people } returns people
        every { mixpanel.anonymousId } returns "install-1"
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

    @Test
    fun `withdrawing consent sends the profile deletion before opting out`() {
        backend.setEnabled(true)

        backend.setEnabled(false)

        verifyOrder {
            people.deleteUser()
            mixpanel.flush()
            mixpanel.optOutTracking()
        }
    }

    @Test
    fun `opting in loads the flags each time`() {
        backend.setEnabled(true)
        backend.setEnabled(false)
        backend.setEnabled(true)

        verifyOrder {
            mixpanel.optInTracking()
            flags.loadFlags()
            mixpanel.optOutTracking()
            mixpanel.optInTracking()
            flags.loadFlags()
        }
    }

    @Test
    fun `no variant is read before the first consent`() {
        assertThat(backend.variant("pick_fill_target")).isNull()
        assertThat(created).isEqualTo(0)
    }

    @Test
    fun `the variant comes from the loaded flags`() {
        every { flags.getVariantValueSync("pick_fill_target", "control") } returns "treatment"
        backend.setEnabled(true)

        assertThat(backend.variant("pick_fill_target")).isEqualTo("treatment")
    }

    @Test
    fun `there is no install id before consent`() {
        assertThat(backend.installId()).isNull()
        backend.identify("install-1")

        assertThat(created).isEqualTo(0)
    }

    @Test
    fun `the install id is the SDK's anonymous id`() {
        backend.setEnabled(true)

        assertThat(backend.installId()).isEqualTo("install-1")
    }

    @Test
    fun `identify sets the identity and the profile`() {
        backend.setEnabled(true)

        backend.identify("install-1")

        verifyOrder {
            mixpanel.identify("install-1")
            people.setMap(
                mapOf("build_type" to "debug", "app_language" to "en-GB", "install_id" to "install-1"),
            )
        }
    }
}
