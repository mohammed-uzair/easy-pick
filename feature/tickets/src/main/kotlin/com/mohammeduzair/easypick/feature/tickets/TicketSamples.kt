package com.mohammeduzair.easypick.feature.tickets

import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.model.TicketType
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

/** One state per thing the screen can look like. Previews and screenshot tests both use them. */
internal object TicketSamples {
    val empty = TicketState()
    val filled =
        TicketState(
            type = TicketType.UI_FIX,
            description = "The route list overlaps the search field when the text is large.",
            pictures = persistentListOf("content://sample/1", "content://sample/2"),
        )
    val full = filled.copy(pictures = List(MAX_PICTURES) { "content://sample/$it" }.toImmutableList())
    val sending = filled.copy(isSending = true)
    val failed = filled.copy(error = AppError.Offline)
    val created = filled.copy(ticketNumber = "TCK-20261223-0001")
}
