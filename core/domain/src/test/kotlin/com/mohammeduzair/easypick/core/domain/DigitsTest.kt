package com.mohammeduzair.easypick.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DigitsTest {
    @Test
    fun `digits of other scripts become ASCII and the rest stays`() {
        assertThat("\u0661\u0662\u0669".asciiDigits()).isEqualTo("129")
        assertThat("\u06F0\u06F4".asciiDigits()).isEqualTo("04")
        assertThat("route \u0967 A-7".asciiDigits()).isEqualTo("route 1 A-7")
    }
}
