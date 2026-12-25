package com.mohammeduzair.easypick.core.model

enum class TicketType { BUG, CRASH, FEATURE, FEEDBACK, UI_FIX }

data class NewTicket(
    val type: TicketType,
    val description: String,
    /** Content addresses of the attached files, as text. */
    val attachments: List<String>,
    /** The same on every attempt to send one ticket, so that the server creates it once. */
    val idempotencyKey: String,
)

@JvmInline
value class TicketNumber(
    val value: String,
)
