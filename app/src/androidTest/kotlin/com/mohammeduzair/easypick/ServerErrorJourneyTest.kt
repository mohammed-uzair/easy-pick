package com.mohammeduzair.easypick

import com.mohammeduzair.easypick.core.mockapi.Endpoint
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.net.HttpURLConnection
import com.mohammeduzair.easypick.core.ui.R as UiR
import com.mohammeduzair.easypick.feature.picking.R as PickingR
import com.mohammeduzair.easypick.feature.routes.R as RoutesR

@HiltAndroidTest
internal class ServerErrorJourneyTest {
    @get:Rule
    val journey = JourneyRule(this)

    @Test
    fun aRefusedClaimSaysThatTheRouteIsTaken() {
        with(journey.robot) {
            journey.server.refuseNext(Endpoint.LOCK, HttpURLConnection.HTTP_CONFLICT, "ROUTE_LOCKED")
            skipOnboarding()
            click(text(R.string.tab_routes))
            claimRoute(UiR.string.status_open)
            waitFor(text(RoutesR.string.routes_locked_title))
            click(text(RoutesR.string.routes_ok))
            waitUntilGone(text(RoutesR.string.routes_locked_title))
            seeRoute(UiR.string.status_open)
        }
    }

    @Test
    fun aServerFailureIsRetriedAndTheRouteIsSent() {
        with(journey.robot) {
            claimRouteAndPickThreeProducts()
            journey.server.refuseNext(Endpoint.SUBMIT, HttpURLConnection.HTTP_UNAVAILABLE)
            finishRoute()
            runQueuedWorkExpectingRetry(SUBMIT_WORK)
            seeRouteWaitingToSync()
            runQueuedWork(SUBMIT_WORK)
            seeRoutePartiallyServed()

            val submits = journey.server.calls.filter { it.endpoint == Endpoint.SUBMIT }
            assertEquals(2, submits.size)
            assertEquals(submits.first().body, submits.last().body)
        }
    }

    @Test
    fun aSubmitRefusedForAMissingLockCanBeTriedAgain() {
        with(journey.robot) {
            claimRouteAndPickThreeProducts()
            journey.server.refuseNext(Endpoint.SUBMIT, HttpURLConnection.HTTP_CONFLICT, "LOCK_REQUIRED")
            finishRoute()
            runQueuedWorkOnce(SUBMIT_WORK)

            claimRoute(UiR.string.status_in_progress, RoutesR.string.routes_sync_failed)
            waitFor(text(PickingR.string.products_not_sent))
            waitFor(text(UiR.string.error_lock_required))
            seePickedCount(3)

            click(text(PickingR.string.products_retry))
            runQueuedWork(SUBMIT_WORK)
            leaveProducts()
            seeRoutePartiallyServed()
        }
    }

    @Test
    fun aSubmitRefusedBecauseTheRouteIsTakenKeepsThePicks() {
        with(journey.robot) {
            claimRouteAndPickThreeProducts()
            journey.server.refuseNext(Endpoint.SUBMIT, HttpURLConnection.HTTP_CONFLICT, "ROUTE_LOCKED")
            finishRoute()
            runQueuedWorkOnce(SUBMIT_WORK)

            claimRoute(UiR.string.status_in_progress, RoutesR.string.routes_sync_failed)
            waitFor(text(UiR.string.error_route_locked))
            seePickedCount(3)
        }
    }
}
