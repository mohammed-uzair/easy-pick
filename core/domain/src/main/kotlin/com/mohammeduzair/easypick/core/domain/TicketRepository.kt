package com.mohammeduzair.easypick.core.domain

import com.mohammeduzair.easypick.core.model.NewTicket
import com.mohammeduzair.easypick.core.model.TicketNumber

fun interface TicketRepository {
    suspend fun create(ticket: NewTicket): Outcome<TicketNumber>
}
