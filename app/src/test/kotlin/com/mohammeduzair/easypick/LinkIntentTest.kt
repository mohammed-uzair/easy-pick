package com.mohammeduzair.easypick

import android.app.Application
import android.content.Intent
import androidx.core.net.toUri
import androidx.lifecycle.DEFAULT_ARGS_KEY
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val LINK = "easypick://routes?source="

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], application = Application::class)
class LinkIntentTest {
    private fun view(link: String) = Intent(Intent.ACTION_VIEW, link.toUri())

    @Test
    fun `a link longer than the limit is ignored`() {
        val longest = LINK.padEnd(2000, 'a')

        assertThat(linkToOpen(view(longest))).isEqualTo(longest.toUri())
        assertThat(linkToOpen(view(longest + "a"))).isNull()
    }

    @Test
    fun `a link from the list of recent apps is ignored`() {
        val intent = view("easypick://routes").addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)

        assertThat(linkToOpen(intent)).isNull()
    }

    @Test
    fun `the extras of an intent cannot set the waiting link`() {
        val intent = view("easypick://routes").putExtra("deep_link", "easypick://settings")
        val activity = Robolectric.buildActivity(MainActivity::class.java, intent).get()

        val defaults = activity.defaultViewModelCreationExtras[DEFAULT_ARGS_KEY]

        assertThat(defaults?.keySet().orEmpty()).isEmpty()
    }
}
