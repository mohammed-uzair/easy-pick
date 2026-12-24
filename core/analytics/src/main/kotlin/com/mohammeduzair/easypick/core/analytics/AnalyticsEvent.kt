package com.mohammeduzair.easypick.core.analytics

import com.mohammeduzair.easypick.core.model.RouteStatus

/** Everything the app can report. Nothing here may carry typed text or data about a person. */
sealed interface AnalyticsEvent {
    data object AppOpened : AnalyticsEvent

    data class RouteOpened(
        val number: Int,
    ) : AnalyticsEvent

    data class ProductOpened(
        val routeNumber: Int,
        val number: Int,
    ) : AnalyticsEvent

    /** [seconds] runs from showing the product to saving its pick. */
    data class PickConfirmed(
        val routeNumber: Int,
        val number: Int,
        val seconds: Long,
        val matchesTarget: Boolean,
        val usedFillTarget: Boolean,
    ) : AnalyticsEvent

    data class RouteSubmitted(
        val number: Int,
        val status: RouteStatus,
    ) : AnalyticsEvent

    data class ScanUsed(
        val target: ScanTarget,
    ) : AnalyticsEvent

    /** [name] is a fixed screen name from the code. */
    data class ScreenViewed(
        val name: String,
    ) : AnalyticsEvent

    /** Frames drawn during one visit to the foreground, and how many of them were too slow. */
    data class FramesRendered(
        val total: Int,
        val janky: Int,
    ) : AnalyticsEvent
}

enum class ScanTarget { ROUTE, PRODUCT }
