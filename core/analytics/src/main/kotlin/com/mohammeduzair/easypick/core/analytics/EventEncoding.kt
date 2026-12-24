package com.mohammeduzair.easypick.core.analytics

/** The name under which every tracker receives the event. */
internal val AnalyticsEvent.eventName: String
    get() =
        when (this) {
            AnalyticsEvent.AppOpened -> "app_opened"
            is AnalyticsEvent.RouteOpened -> "route_opened"
            is AnalyticsEvent.ProductOpened -> "product_opened"
            is AnalyticsEvent.PickConfirmed -> "pick_confirmed"
            is AnalyticsEvent.RouteSubmitted -> "route_submitted"
            is AnalyticsEvent.ScanUsed -> "scan_used"
            is AnalyticsEvent.ScreenViewed -> "screen_viewed"
            is AnalyticsEvent.FramesRendered -> "frames_rendered"
        }

internal val AnalyticsEvent.params: Map<String, Any>
    get() =
        when (this) {
            AnalyticsEvent.AppOpened -> {
                emptyMap()
            }

            is AnalyticsEvent.RouteOpened -> {
                mapOf("route_number" to number)
            }

            is AnalyticsEvent.ProductOpened -> {
                mapOf("route_number" to routeNumber, "product_number" to number)
            }

            is AnalyticsEvent.PickConfirmed -> {
                mapOf(
                    "route_number" to routeNumber,
                    "product_number" to number,
                    "seconds_to_confirm" to seconds,
                    "matches_target" to matchesTarget,
                    "used_fill_target" to usedFillTarget,
                )
            }

            is AnalyticsEvent.RouteSubmitted -> {
                mapOf("route_number" to number, "status" to status.name.lowercase())
            }

            is AnalyticsEvent.ScanUsed -> {
                mapOf("target" to target.name.lowercase())
            }

            is AnalyticsEvent.ScreenViewed -> {
                mapOf("screen_name" to name)
            }

            is AnalyticsEvent.FramesRendered -> {
                mapOf("total_frames" to total, "janky_frames" to janky)
            }
        }
