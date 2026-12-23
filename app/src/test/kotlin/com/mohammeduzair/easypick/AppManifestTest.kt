package com.mohammeduzair.easypick

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class AppManifestTest {
    private val flags = ApplicationProvider.getApplicationContext<Application>().applicationInfo.flags

    @Test
    fun `traffic without encryption is refused`() {
        assertThat(flags and ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC).isEqualTo(0)
    }

    @Test
    fun `the database and settings are not backed up`() {
        assertThat(flags and ApplicationInfo.FLAG_ALLOW_BACKUP).isEqualTo(0)
    }
}
