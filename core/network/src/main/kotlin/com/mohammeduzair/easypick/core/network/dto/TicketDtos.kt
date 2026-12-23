package com.mohammeduzair.easypick.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class TicketDto(
    val type: TicketTypeDto,
    val description: String,
    val appVersion: String,
)

@Serializable
internal data class TicketNumberDto(
    val ticketNumber: String,
)
