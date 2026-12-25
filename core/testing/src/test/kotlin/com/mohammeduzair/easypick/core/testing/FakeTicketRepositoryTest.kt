package com.mohammeduzair.easypick.core.testing

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.NewTicket
import com.mohammeduzair.easypick.core.model.TicketNumber
import com.mohammeduzair.easypick.core.model.TicketType
import kotlinx.coroutines.test.runTest
import org.junit.Test

class FakeTicketRepositoryTest {
    @Test
    fun `answers with its start number until told otherwise and records the ticket`() =
        runTest {
            val repository = FakeTicketRepository(TicketNumber("T-7"))
            val ticket = NewTicket(TicketType.BUG, "Broken", attachments = emptyList(), idempotencyKey = "key")

            assertThat(repository.create(ticket)).isEqualTo(Outcome.Success(TicketNumber("T-7")))
            repository.onCreate = { Outcome.Failure(AppError.Offline) }
            assertThat(repository.create(ticket)).isEqualTo(Outcome.Failure(AppError.Offline))

            assertThat(repository.createdTickets).containsExactly(ticket, ticket)
        }
}
