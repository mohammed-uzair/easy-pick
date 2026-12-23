package com.mohammeduzair.easypick.feature.picking.pick

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.testing.testPendingSubmission
import com.mohammeduzair.easypick.core.testing.testPick
import com.mohammeduzair.easypick.core.testing.testProduct
import org.junit.Test

class PickStateTest {
    private val milk = testProduct(number = 1, unitsPerCrate = 40, freshLoad = Quantity(2, 50))

    private fun state(input: PickInput = PickInput(productNumber = 1)) =
        pickState(140, listOf(milk), emptyList(), input)

    @Test
    fun `an untouched product has empty fields and a target from the fresh load`() {
        val shown = state()

        assertThat(shown.crates).isEmpty()
        assertThat(shown.pieces).isEmpty()
        assertThat(shown.targetUnits).isEqualTo(130)
        assertThat(shown.enteredUnits).isEqualTo(0)
    }

    @Test
    fun `the saved quantity fills the fields, and typing wins over it`() {
        val saved = milk.copy(pick = testPick(Quantity(3, 4)))

        val reopened = pickState(140, listOf(saved), emptyList(), PickInput(productNumber = 1))
        val typed = pickState(140, listOf(saved), emptyList(), PickInput(productNumber = 1, pieces = "9"))

        assertThat(reopened.crates to reopened.pieces).isEqualTo("3" to "4")
        assertThat(typed.crates to typed.pieces).isEqualTo("3" to "9")
    }

    @Test
    fun `loose pieces count as full crates in the live line`() {
        val shown = state(PickInput(productNumber = 1, crates = "2", pieces = "95"))

        assertThat(shown.entered).isEqualTo(Quantity(4, 15))
        assertThat(shown.enteredUnits).isEqualTo(175)
    }

    @Test
    fun `without units per crate nothing is converted`() {
        val broken = milk.copy(unitsPerCrate = 0)

        val shown = pickState(140, listOf(broken), emptyList(), PickInput(productNumber = 1, pieces = "95"))

        assertThat(shown.hasInvalidUnits).isTrue()
        assertThat(shown.entered).isNull()
        assertThat(shown.targetUnits).isNull()
        assertThat(shown.pieces).isEqualTo("95")
    }

    @Test
    fun `only a route that waits to be sent is locked`() {
        fun locked(
            route: Int,
            state: SubmissionState,
        ) = pickState(140, listOf(milk), listOf(testPendingSubmission(route, state)), PickInput(1)).isLocked

        assertThat(locked(140, SubmissionState.PENDING)).isTrue()
        assertThat(locked(140, SubmissionState.FAILED)).isFalse()
        assertThat(locked(141, SubmissionState.PENDING)).isFalse()
    }

    @Test
    fun `next and previous follow the shown order, or the numbers without one`() {
        val products = listOf(1, 2, 3, 4).map { testProduct(number = it) }
        val order = listOf(3, 1, 4)

        assertThat(neighbour(order, products, current = 3, step = 1)).isEqualTo(1)
        assertThat(neighbour(order, products, current = 1, step = -1)).isEqualTo(3)
        assertThat(neighbour(order, products, current = 4, step = 1)).isNull()
        assertThat(neighbour(order, products, current = 3, step = -1)).isNull()
        assertThat(neighbour(emptyList(), products, current = 2, step = 1)).isEqualTo(3)
    }
}
