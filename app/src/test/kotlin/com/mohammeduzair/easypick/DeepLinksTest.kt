package com.mohammeduzair.easypick

import android.app.Application
import androidx.core.net.toUri
import androidx.navigation3.runtime.NavKey
import com.google.common.truth.Truth.assertThat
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
    fun `a route link opens the list and names the route`() {
        assertOpens("routes/129", RoutesKey)
        Prefixes.forEach { prefix ->
            val link = prefix + "routes/129"
            assertWithMessage(link).that(deepLinkTarget(link.toUri())?.routeNumber).isEqualTo(129)
        }
        assertThat(deepLinkTarget("easypick://routes".toUri())?.routeNumber).isNull()
    }

    @Test
    fun `a route link needs a positive number and nothing after it`() {
        assertIgnored(
            "easypick://routes/0",
            "easypick://routes/-1",
            "easypick://routes/abc",
            "easypick://routes/99999999999",
            "easypick://routes/129/picks",
        )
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
