package com.mohammeduzair.easypick.core.domain

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.RouteStatus
import org.junit.Assert.assertThrows
import org.junit.Test

class PickStatusRulesTest {
    private val freshLoad = Quantity(2, 0)

    @Test
    fun `nothing entered is not picked`() {
        assertThat(pickStatus(Quantity(0, 0), freshLoad, 12)).isEqualTo(PickStatus.NOT_PICKED)
        assertThat(pickStatus(Quantity(0, 0), Quantity(0, 0), 12)).isEqualTo(PickStatus.NOT_PICKED)
    }

    @Test
    fun `less than the fresh load is partially picked`() {
        assertThat(pickStatus(Quantity(0, 1), freshLoad, 12)).isEqualTo(PickStatus.PARTIALLY_PICKED)
        assertThat(pickStatus(Quantity(1, 11), freshLoad, 12)).isEqualTo(PickStatus.PARTIALLY_PICKED)
    }

    @Test
    fun `the fresh load or more is picked, however it is split`() {
        assertThat(pickStatus(Quantity(2, 0), freshLoad, 12)).isEqualTo(PickStatus.PICKED)
        assertThat(pickStatus(Quantity(0, 24), freshLoad, 12)).isEqualTo(PickStatus.PICKED)
        assertThat(pickStatus(Quantity(3, 0), freshLoad, 12)).isEqualTo(PickStatus.PICKED)
    }

    @Test
    fun `without a usable crate size any amount is picked`() {
        assertThat(pickStatus(Quantity(0, 1), freshLoad, 0)).isEqualTo(PickStatus.PICKED)
        assertThat(pickStatus(Quantity(1, 0), freshLoad, 0)).isEqualTo(PickStatus.PICKED)
        assertThat(pickStatus(Quantity(0, 0), freshLoad, 0)).isEqualTo(PickStatus.NOT_PICKED)
    }

    @Test
    fun `negative amounts are refused`() {
        assertThrows(IllegalArgumentException::class.java) { pickStatus(Quantity(-1, 0), freshLoad, 12) }
        assertThrows(IllegalArgumentException::class.java) { pickStatus(freshLoad, Quantity(0, -1), 12) }
        assertThrows(IllegalArgumentException::class.java) { pickStatus(freshLoad, Quantity(0, -1), 0) }
    }

    @Test
    fun `a route with no products or nothing picked has no status to submit`() {
        assertThat(routeStatusAfterSubmit(emptyList())).isNull()
        assertThat(routeStatusAfterSubmit(listOf(PickStatus.NOT_PICKED, PickStatus.NOT_PICKED))).isNull()
    }

    @Test
    fun `a route with every product picked is served`() {
        assertThat(routeStatusAfterSubmit(listOf(PickStatus.PICKED, PickStatus.PICKED)))
            .isEqualTo(RouteStatus.SERVED)
    }

    @Test
    fun `any other route is partially served`() {
        listOf(
            listOf(PickStatus.PICKED, PickStatus.NOT_PICKED),
            listOf(PickStatus.PICKED, PickStatus.PARTIALLY_PICKED),
            listOf(PickStatus.PARTIALLY_PICKED),
            listOf(PickStatus.PARTIALLY_PICKED, PickStatus.NOT_PICKED),
        ).forEach {
            assertThat(routeStatusAfterSubmit(it)).isEqualTo(RouteStatus.PARTIALLY_SERVED)
        }
    }
}
