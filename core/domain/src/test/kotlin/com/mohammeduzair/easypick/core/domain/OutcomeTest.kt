package com.mohammeduzair.easypick.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OutcomeTest {
    @Test
    fun `map changes the value of a success`() {
        assertThat(Outcome.Success(2).map { it * 3 }).isEqualTo(Outcome.Success(6))
    }

    @Test
    fun `map keeps a failure`() {
        val failure: Outcome<Int> = Outcome.Failure(AppError.Offline)

        assertThat(failure.map { it * 3 }).isEqualTo(failure)
    }
}
