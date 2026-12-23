package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.TicketRepository
import com.mohammeduzair.easypick.core.model.NewTicket
import com.mohammeduzair.easypick.core.model.TicketNumber
import com.mohammeduzair.easypick.core.network.TicketRemoteDataSource
import javax.inject.Inject

internal class DefaultTicketRepository
    @Inject
    constructor(
        private val remote: TicketRemoteDataSource,
        private val attachments: AttachmentReader,
        private val settings: CachedSettings,
    ) : TicketRepository {
        override suspend fun create(ticket: NewTicket): Outcome<TicketNumber> {
            settings.current()
            return attachments.read(ticket.attachments).fold(
                onSuccess = { remote.create(ticket, it) },
                onFailure = { Outcome.Failure(AppError.Unexpected(it)) },
            )
        }
    }
