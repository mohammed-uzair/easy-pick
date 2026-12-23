package com.mohammeduzair.easypick.core.domain

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import org.junit.Test

class RouteAccessTest {
    @Test
    fun `a served route cannot be opened, whoever holds it`() {
        RouteLock.entries.forEach { lock ->
            assertThat(route(1).copy(status = RouteStatus.SERVED, lock = lock).access())
                .isEqualTo(RouteAccess.ALREADY_SERVED)
        }
    }

    @Test
    fun `a route held by another device cannot be opened`() {
        assertThat(route(1).copy(status = RouteStatus.SERVING, lock = RouteLock.HELD_BY_OTHER).access())
            .isEqualTo(RouteAccess.HELD_BY_OTHER)
    }

    @Test
    fun `open, own and partially served routes can be opened`() {
        listOf(
            route(1),
            route(2).copy(status = RouteStatus.SERVING, lock = RouteLock.HELD_BY_ME),
            route(3).copy(status = RouteStatus.PARTIALLY_SERVED),
        ).forEach {
            assertThat(it.access()).isEqualTo(RouteAccess.ALLOWED)
        }
    }
}
