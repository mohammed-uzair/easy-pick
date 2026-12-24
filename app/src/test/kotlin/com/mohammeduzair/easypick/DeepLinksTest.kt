package com.mohammeduzair.easypick

import android.app.Application
import androidx.core.net.toUri
import androidx.navigation3.runtime.NavKey
import com.google.common.truth.Truth.assertWithMessage
import com.mohammeduzair.easypick.core.navigation.RoutesKey
import com.mohammeduzair.easypick.core.navigation.SettingsKey
import com.mohammeduzair.easypick.core.navigation.StatisticsKey
import com.mohammeduzair.easypick.core.navigation.TicketKey
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val Prefixes =
    listOf("easypick://", "https://mohammeduzair.com/easypick/", "http://mohammeduzair.com/easypick/")

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class DeepLinksTest {
    private fun assertOpens(
        path: String,
        vararg stack: NavKey,
    ) {
        Prefixes.forEach { prefix ->
            val link = prefix + path
            assertWithMessage(link).that(deepLinkTarget(link.toUri())?.stack).isEqualTo(stack.toList())
        }
    }

    private fun assertIgnored(vararg links: String) {
        links.forEach { link -> assertWithMessage(link).that(deepLinkTarget(link.toUri())).isNull() }
    }

    @Test
    fun `each tab has a link`() {
        assertOpens("routes", RoutesKey)
        assertOpens("statistics", StatisticsKey)
        assertOpens("settings", SettingsKey)
    }

    @Test
    fun `the report link opens the form above Settings`() {
        assertOpens("report", SettingsKey, TicketKey)
    }

    @Test
    fun `an unknown query parameter is ignored`() {
        assertOpens("routes?source=mail", RoutesKey)
    }

    @Test
    fun `other links lead nowhere`() {
        assertIgnored(
            "easypick://unknown",
            "easypick:routes",
            "https://example.com/easypick/routes",
            "https://www.mohammeduzair.com/easypick/routes",
            "https://mohammeduzair.com/routes",
            "easypick://routes/extra",
        )
    }
}
