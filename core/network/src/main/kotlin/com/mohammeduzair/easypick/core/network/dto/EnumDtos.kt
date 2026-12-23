package com.mohammeduzair.easypick.core.network.dto

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@KeepGeneratedSerializer
@Serializable(with = RouteStatusDtoSerializer::class)
internal enum class RouteStatusDto {
    @SerialName("NOT_SERVED")
    NOT_SERVED,

    @SerialName("SERVING")
    SERVING,

    @SerialName("PARTIALLY_SERVED")
    PARTIALLY_SERVED,

    @SerialName("SERVED")
    SERVED,

    @SerialName("UNKNOWN")
    UNKNOWN,
}

@OptIn(ExperimentalSerializationApi::class)
internal object RouteStatusDtoSerializer : FallbackEnumSerializer<RouteStatusDto>(
    RouteStatusDto.generatedSerializer(),
    RouteStatusDto.entries,
    RouteStatusDto.UNKNOWN,
)

@OptIn(ExperimentalSerializationApi::class)
@KeepGeneratedSerializer
@Serializable(with = RouteLockDtoSerializer::class)
internal enum class RouteLockDto {
    @SerialName("FREE")
    FREE,

    @SerialName("HELD_BY_ME")
    HELD_BY_ME,

    @SerialName("HELD_BY_OTHER")
    HELD_BY_OTHER,

    @SerialName("UNKNOWN")
    UNKNOWN,
}

@OptIn(ExperimentalSerializationApi::class)
internal object RouteLockDtoSerializer : FallbackEnumSerializer<RouteLockDto>(
    RouteLockDto.generatedSerializer(),
    RouteLockDto.entries,
    RouteLockDto.UNKNOWN,
)

@OptIn(ExperimentalSerializationApi::class)
@KeepGeneratedSerializer
@Serializable(with = ProductGroupDtoSerializer::class)
internal enum class ProductGroupDto {
    @SerialName("BAKERY")
    BAKERY,

    @SerialName("POULTRY")
    POULTRY,

    @SerialName("DAIRY")
    DAIRY,

    @SerialName("IPNC")
    IPNC,

    @SerialName("NON_IPNC")
    NON_IPNC,

    @SerialName("CUSTOMER")
    CUSTOMER,

    @SerialName("UNKNOWN")
    UNKNOWN,
}

@OptIn(ExperimentalSerializationApi::class)
internal object ProductGroupDtoSerializer : FallbackEnumSerializer<ProductGroupDto>(
    ProductGroupDto.generatedSerializer(),
    ProductGroupDto.entries,
    ProductGroupDto.UNKNOWN,
)

@OptIn(ExperimentalSerializationApi::class)
@KeepGeneratedSerializer
@Serializable(with = TicketTypeDtoSerializer::class)
internal enum class TicketTypeDto {
    @SerialName("BUG")
    BUG,

    @SerialName("CRASH")
    CRASH,

    @SerialName("FEATURE")
    FEATURE,

    @SerialName("FEEDBACK")
    FEEDBACK,

    @SerialName("UI_FIX")
    UI_FIX,

    @SerialName("UNKNOWN")
    UNKNOWN,
}

@OptIn(ExperimentalSerializationApi::class)
internal object TicketTypeDtoSerializer : FallbackEnumSerializer<TicketTypeDto>(
    TicketTypeDto.generatedSerializer(),
    TicketTypeDto.entries,
    TicketTypeDto.UNKNOWN,
)
