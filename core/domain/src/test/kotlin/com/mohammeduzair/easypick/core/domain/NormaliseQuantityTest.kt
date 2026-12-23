package com.mohammeduzair.easypick.core.domain

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.Quantity
import org.junit.Assert.assertThrows
import org.junit.Test

class NormaliseQuantityTest {
    @Test
    fun `loose pieces are turned into crates and the units are counted`() {
        val vectors =
            listOf(
                Vector(crates = 2, pieces = 5, perCrate = 12, outCrates = 2, outPieces = 5, units = 29),
                Vector(crates = 2, pieces = 30, perCrate = 12, outCrates = 4, outPieces = 6, units = 54),
                Vector(crates = 0, pieces = 12, perCrate = 12, outCrates = 1, outPieces = 0, units = 12),
                Vector(crates = 3, pieces = 4, perCrate = 1, outCrates = 7, outPieces = 0, units = 7),
                Vector(crates = 0, pieces = 0, perCrate = 24, outCrates = 0, outPieces = 0, units = 0),
                Vector(crates = 2, pieces = 95, perCrate = 40, outCrates = 4, outPieces = 15, units = 175),
                Vector(crates = 0, pieces = 40, perCrate = 40, outCrates = 1, outPieces = 0, units = 40),
                Vector(crates = 3, pieces = 0, perCrate = 12, outCrates = 3, outPieces = 0, units = 36),
            )

        vectors.forEach {
            assertThat(Quantity(it.crates, it.pieces).normalised(it.perCrate))
                .isEqualTo(NormalisedQuantity.Valid(Quantity(it.outCrates, it.outPieces), it.units))
        }
    }

    @Test
    fun `without a usable crate size the input is kept`() {
        listOf(Quantity(5, 5), Quantity(5, 7)).forEach { input ->
            listOf(0, -1).forEach { perCrate ->
                assertThat(input.normalised(perCrate)).isEqualTo(NormalisedQuantity.InvalidUnitsPerCrate(input))
            }
        }
    }

    @Test
    fun `negative input is refused`() {
        assertThrows(IllegalArgumentException::class.java) { Quantity(-1, 0).normalised(12) }
        assertThrows(IllegalArgumentException::class.java) { Quantity(0, -1).normalised(12) }
        assertThrows(IllegalArgumentException::class.java) { Quantity(0, -1).normalised(0) }
    }

    private data class Vector(
        val crates: Int,
        val pieces: Int,
        val perCrate: Int,
        val outCrates: Int,
        val outPieces: Int,
        val units: Int,
    )
}
