package com.mohammeduzair.easypick.feature.home

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.testing.testAppSettings
import com.mohammeduzair.easypick.core.testing.testPendingSubmission
import com.mohammeduzair.easypick.core.testing.testRoute
import kotlinx.datetime.LocalDate
import org.junit.Test

class HomeStateTest {
    private val today = LocalDate(2026, 3, 14)

    private fun held(
        number: Int,
        status: RouteStatus = RouteStatus.SERVING,
    ) = testRoute(number = number, status = status, lock = RouteLock.HELD_BY_ME)

    @Test
    fun `the lowest numbered route held by this device is offered to continue`() {
        val routes = listOf(held(250), held(140), testRoute(number = 100))

        val state = homeState(routes, emptyList(), testAppSettings(), today, HomeInput())

        assertThat(state.continueRoute).isEqualTo(140)
    }

    @Test
    fun `served, submitted and foreign routes are not offered`() {
        val routes =
            listOf(
                held(140, RouteStatus.SERVED),
                held(141),
                testRoute(number = 142, status = RouteStatus.SERVING, lock = RouteLock.HELD_BY_OTHER),
            )

        val state =
            homeState(routes, listOf(testPendingSubmission(141)), testAppSettings(), today, HomeInput())

        assertThat(state.continueRoute).isNull()
    }

    @Test
    fun `progress counts served routes of all`() {
        val routes = listOf(testRoute(1, status = RouteStatus.SERVED), testRoute(2), testRoute(3))

        val state = homeState(routes, emptyList(), testAppSettings(), today, HomeInput())

        assertThat(state.servedCount).isEqualTo(1)
        assertThat(state.totalCount).isEqualTo(3)
    }

    @Test
    fun `refused submissions are counted apart from waiting ones`() {
        val pending =
            listOf(testPendingSubmission(1), testPendingSubmission(2, state = SubmissionState.FAILED))

        val state = homeState(emptyList(), pending, testAppSettings(), today, HomeInput())

        assertThat(state.waitingCount).isEqualTo(1)
        assertThat(state.failedCount).isEqualTo(1)
    }

    @Test
    fun `the stored sales date wins over today`() {
        val stored = LocalDate(2026, 3, 10)

        val chosen =
            homeState(emptyList(), emptyList(), testAppSettings(salesDate = stored), today, HomeInput())
        val unset = homeState(emptyList(), emptyList(), testAppSettings(), today, HomeInput())

        assertThat(chosen.date).isEqualTo(stored)
        assertThat(unset.date).isEqualTo(today)
    }
}
