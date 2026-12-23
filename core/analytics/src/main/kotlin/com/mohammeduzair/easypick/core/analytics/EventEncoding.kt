package com.mohammeduzair.easypick.core.analytics

/** The name under which every tracker receives the event. */
internal val AnalyticsEvent.eventName: String
    get() =
        when (this) {
            AnalyticsEvent.AppOpened -> "app_opened"
            is AnalyticsEvent.RouteOpened -> "route_opened"
            is AnalyticsEvent.ProductOpened -> "product_opened"
            is AnalyticsEvent.RouteSubmitted -> "route_submitted"
            is AnalyticsEvent.ScanUsed -> "scan_used"
            is AnalyticsEvent.ScreenViewed -> "screen_viewed"
        }

internal val AnalyticsEvent.params: Map<String, Any>
    get() =
        when (this) {
            AnalyticsEvent.AppOpened -> emptyMap()
            is AnalyticsEvent.RouteOpened -> mapOf("route_number" to number)
            is AnalyticsEvent.ProductOpened -> mapOf("product_number" to number)
            is AnalyticsEvent.RouteSubmitted -> mapOf("route_number" to number, "status" to status.name.lowercase())
            is AnalyticsEvent.ScanUsed -> mapOf("target" to target.name.lowercase())
            is AnalyticsEvent.ScreenViewed -> mapOf("screen_name" to name)
        }
