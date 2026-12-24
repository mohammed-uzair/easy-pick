package com.mohammeduzair.easypick

import android.app.Application
import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], application = Application::class)
class AppManifestTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val flags = context.applicationInfo.flags

    /** The activity of this app that a link from a browser would open. */
    private fun activityFor(link: String): String? =
        Intent(Intent.ACTION_VIEW, link.toUri())
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .setPackage(context.packageName)
            .resolveActivity(context.packageManager)
            ?.className

    @Test
    fun `traffic without encryption is refused`() {
        assertThat(flags and ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC).isEqualTo(0)
    }

    @Test
    fun `links with the own scheme open the app`() {
        assertThat(activityFor("easypick://statistics")).isEqualTo(MainActivity::class.java.name)
    }

    @Test
    fun `links below the easypick path of the website open the app`() {
        val app = MainActivity::class.java.name

        assertThat(activityFor("https://mohammeduzair.com/easypick/statistics")).isEqualTo(app)
        assertThat(activityFor("http://mohammeduzair.com/easypick/statistics")).isEqualTo(app)
    }

    @Test
    fun `the rest of the website is left to the browser`() {
        assertThat(activityFor("https://mohammeduzair.com/")).isNull()
        assertThat(activityFor("https://mohammeduzair.com/easypickother")).isNull()
    }

    @Test
    fun `the database and settings are not backed up`() {
        assertThat(flags and ApplicationInfo.FLAG_ALLOW_BACKUP).isEqualTo(0)
    }
}
