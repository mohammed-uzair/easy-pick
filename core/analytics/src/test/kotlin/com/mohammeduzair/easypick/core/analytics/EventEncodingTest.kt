package com.mohammeduzair.easypick.core.analytics

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.RouteStatus
import org.junit.Test

class EventEncodingTest {
    private val expected: Map<AnalyticsEvent, Pair<String, Map<String, Any>>> =
        mapOf(
            AnalyticsEvent.AppOpened to ("app_opened" to emptyMap()),
            AnalyticsEvent.RouteOpened(7) to ("route_opened" to mapOf("route_number" to 7)),
            AnalyticsEvent.ProductOpened(7, 4012) to
                ("product_opened" to mapOf("route_number" to 7, "product_number" to 4012)),
            AnalyticsEvent.PickConfirmed(7, 4012, seconds = 9, matchesTarget = true, usedFillTarget = false) to
                (
                    "pick_confirmed" to
                        mapOf(
                            "route_number" to 7,
                            "product_number" to 4012,
                            "seconds_to_confirm" to 9L,
                            "matches_target" to true,
                            "used_fill_target" to false,
                        )
                ),
            AnalyticsEvent.RouteSubmitted(7, RouteStatus.PARTIALLY_SERVED) to
                ("route_submitted" to mapOf("route_number" to 7, "status" to "partially_served")),
            AnalyticsEvent.ScanUsed(ScanTarget.PRODUCT) to ("scan_used" to mapOf("target" to "product")),
            AnalyticsEvent.ScreenViewed("statistics") to ("screen_viewed" to mapOf("screen_name" to "statistics")),
            AnalyticsEvent.FramesRendered(total = 600, janky = 12) to
                ("frames_rendered" to mapOf("total_frames" to 600, "janky_frames" to 12)),
        )

    @Test
    fun `every event has its name and parameters`() {
        expected.forEach { (event, encoded) ->
            assertThat(event.eventName to event.params).isEqualTo(encoded)
        }
    }

    @Test
    fun `names are short snake case`() {
        expected.keys.forEach { event ->
            (listOf(event.eventName) + event.params.keys).forEach { name ->
                assertThat(name).matches("[a-z]+(_[a-z]+)*")
                assertThat(name.length).isAtMost(40)
            }
        }
    }
}
