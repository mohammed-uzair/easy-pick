package com.mohammeduzair.easypick.core.analytics

import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test

class FirebaseBackendTest {
    private val analytics = mockk<FirebaseAnalytics>(relaxed = true)
    private val crashlytics = mockk<FirebaseCrashlytics>(relaxed = true)
    private val backend = FirebaseBackend(analytics, crashlytics)

    @Test
    fun `withdrawn consent switches collection off and deletes cached crashes`() {
        backend.setEnabled(false)

        verify {
            analytics.setAnalyticsCollectionEnabled(false)
            crashlytics.setCrashlyticsCollectionEnabled(false)
            crashlytics.deleteUnsentReports()
            crashlytics.setUserId("")
        }
    }

    @Test
    fun `identify sets the crash report user id`() {
        backend.identify("install-1")

        verify { crashlytics.setUserId("install-1") }
    }

    @Test
    fun `consent switches collection on and keeps cached crashes`() {
        backend.setEnabled(true)

        verify {
            analytics.setAnalyticsCollectionEnabled(true)
            crashlytics.setCrashlyticsCollectionEnabled(true)
        }
        verify(exactly = 0) { crashlytics.deleteUnsentReports() }
    }
}
