package com.mohammeduzair.easypick.core.network

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.network.di.createJson
import com.mohammeduzair.easypick.core.network.dto.ProductGroupDto
import com.mohammeduzair.easypick.core.network.dto.RouteLockDto
import com.mohammeduzair.easypick.core.network.dto.RouteStatusDto
import com.mohammeduzair.easypick.core.network.dto.TicketTypeDto
import org.junit.Test

class EnumDtoTest {
    private val json = createJson()

    private inline fun <reified E : Enum<E>> assertRoundTrip(entries: List<E>) {
        entries.forEach { value ->
            val text = json.encodeToString<E>(value)

            assertThat(text).isEqualTo("\"${value.name}\"")
            assertThat(json.decodeFromString<E>(text)).isEqualTo(value)
        }
    }

    @Test
    fun `every enum value survives a round trip`() {
        assertRoundTrip(RouteStatusDto.entries)
        assertRoundTrip(RouteLockDto.entries)
        assertRoundTrip(ProductGroupDto.entries)
        assertRoundTrip(TicketTypeDto.entries)
    }

    @Test
    fun `a new value is read as unknown`() {
        assertThat(json.decodeFromString<RouteStatusDto>("\"NEW\"")).isEqualTo(RouteStatusDto.UNKNOWN)
        assertThat(json.decodeFromString<RouteLockDto>("\"NEW\"")).isEqualTo(RouteLockDto.UNKNOWN)
        assertThat(json.decodeFromString<ProductGroupDto>("\"NEW\"")).isEqualTo(ProductGroupDto.UNKNOWN)
        assertThat(json.decodeFromString<TicketTypeDto>("\"NEW\"")).isEqualTo(TicketTypeDto.UNKNOWN)
    }
}
