package com.mohammeduzair.easypick.feature.depots

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.model.Depot
import org.junit.Test

class DepotsStateTest {
    private val north = Depot("101", "North Gate")
    private val harbour = Depot("210", "Harbour")

    @Test
    fun `a refresh without content is loading, not refreshing`() {
        val state = depotsState(emptyList(), DepotsInput(isRefreshing = true))

        assertThat(state.isLoading).isTrue()
        assertThat(state.isRefreshing).isFalse()
    }

    @Test
    fun `a refresh behind content keeps the content`() {
        val state = depotsState(listOf(north), DepotsInput(isRefreshing = true))

        assertThat(state.isLoading).isFalse()
        assertThat(state.isRefreshing).isTrue()
        assertThat(state.depots).containsExactly(north)
    }

    @Test
    fun `a search narrows the list and keeps the total`() {
        val state = depotsState(listOf(north, harbour), DepotsInput(query = "harb"))

        assertThat(state.depots).containsExactly(harbour)
        assertThat(state.totalCount).isEqualTo(2)
    }

    @Test
    fun `an error does not remove the content`() {
        val state = depotsState(listOf(north), DepotsInput(error = AppError.Offline))

        assertThat(state.error).isEqualTo(AppError.Offline)
        assertThat(state.depots).containsExactly(north)
    }
}
