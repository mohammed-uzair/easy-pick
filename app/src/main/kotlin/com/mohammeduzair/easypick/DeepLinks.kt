package com.mohammeduzair.easypick

import android.net.Uri
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.BackStackMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import androidx.navigation3.runtime.deeplink.withBackStack
import com.mohammeduzair.easypick.core.navigation.RoutesKey
import com.mohammeduzair.easypick.core.navigation.SettingsKey
import com.mohammeduzair.easypick.core.navigation.StatisticsKey
import com.mohammeduzair.easypick.core.navigation.TicketKey
import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer

/** Null if the app has no screen for [uri]. */
internal fun deepLinkTarget(uri: Uri): DeepLinkTarget? {
    // Reading the query of an opaque URI such as "easypick:routes" throws.
    if (!uri.isHierarchical) return null
    val request = DeepLinkRequest(uri = uri)
    val match = matchers.mapNotNull { it.match(request) }.maxOrNull()
    val routeNumber = (match?.key as? RouteLink)?.routeNumber
    return match
        ?.takeIf { routeNumber == null || routeNumber > 0 }
        ?.let { DeepLinkTarget(it.backStack, routeNumber) }
}

private val matchers: List<BackStackMatcher<NavKey, NavKey>> =
    listOf(
        matcher("routes", serializer<RoutesKey>(), listOf(RoutesKey)),
        matcher("routes/{routeNumber}", serializer<RouteLink>(), listOf(RoutesKey)),
        matcher("statistics", serializer<StatisticsKey>(), listOf(StatisticsKey)),
        matcher("settings", serializer<SettingsKey>(), listOf(SettingsKey)),
        matcher("report", serializer<TicketKey>(), listOf(SettingsKey, TicketKey)),
    )

private fun <T : NavKey> matcher(
    path: String,
    serializer: KSerializer<T>,
    stack: List<NavKey>,
): BackStackMatcher<T, NavKey> =
    UriDeepLinkMatcher(DeepLinkUri("easypick://$path"), serializer).withBackStack<T, NavKey> { stack }
