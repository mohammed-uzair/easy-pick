package com.mohammeduzair.easypick.core.ui

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.formattedNumber
import com.mohammeduzair.easypick.core.model.Quantity
import org.junit.Test
import java.text.Bidi
import java.util.Locale

class QuantityFiguresTest {
    private val arabic = Locale.forLanguageTag("ar-EG")
    private val quantity = Quantity(crates = 4, pieces = 15)

    @Test
    fun `crates and pieces stand on both sides of a marked slash`() {
        assertThat(quantityFigures(quantity, Locale.ENGLISH)).isEqualTo("4\u200E / \u200E15")
        assertThat(quantityFigures(quantity, arabic))
            .isEqualTo("${formattedNumber(4, arabic)}\u200E / \u200E${formattedNumber(15, arabic)}")
    }

    @Test
    fun `the slash stays left to right between Arabic digits`() {
        val figures = quantityFigures(quantity, arabic)

        val bidi = Bidi(figures, Bidi.DIRECTION_LEFT_TO_RIGHT)

        assertThat(bidi.getLevelAt(figures.indexOf('/'))).isEqualTo(0)
    }
}
