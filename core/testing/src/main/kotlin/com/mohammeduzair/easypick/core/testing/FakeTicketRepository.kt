package com.mohammeduzair.easypick.core.testing

import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.TicketRepository
import com.mohammeduzair.easypick.core.model.NewTicket
import com.mohammeduzair.easypick.core.model.TicketNumber
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory [TicketRepository]. Set [onCreate] to fail a call, or to suspend it until the test lets it
 * answer.
 */
class FakeTicketRepository(
    initial: TicketNumber = TicketNumber("T-1"),
) : TicketRepository {
    private val stored = MutableStateFlow(initial)

    var onCreate: suspend (NewTicket) -> Outcome<TicketNumber> = { Outcome.Success(stored.value) }

    private val created = mutableListOf<NewTicket>()
    val createdTickets: List<NewTicket> get() = created

    /** The number that the next tickets get. */
    fun emit(number: TicketNumber) {
        stored.value = number
    }

    override suspend fun create(ticket: NewTicket): Outcome<TicketNumber> {
        created += ticket
        return onCreate(ticket)
    }
}
