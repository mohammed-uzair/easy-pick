package com.mohammeduzair.easypick.core.domain

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.Depot
import org.junit.Test

class SearchDepotsTest {
    private val north = Depot("101", "North Gate")
    private val harbour = Depot("210", "Harbour")
    private val depots = listOf(north, harbour)

    @Test
    fun `blank query keeps every depot in order`() {
        assertThat(depots.matching("  ")).containsExactly(north, harbour).inOrder()
    }

    @Test
    fun `code matches from its start only`() {
        assertThat(depots.matching("10")).containsExactly(north)
        assertThat(depots.matching("01")).isEmpty()
    }

    @Test
    fun `name matches anywhere and ignores case`() {
        assertThat(depots.matching("BOUR")).containsExactly(harbour)
    }
}
