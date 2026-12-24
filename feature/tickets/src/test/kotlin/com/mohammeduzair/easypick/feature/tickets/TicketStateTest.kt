package com.mohammeduzair.easypick.feature.tickets

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.Locale

class TicketStateTest {
    @Test
    fun `a new form is an empty bug report that can't be sent`() {
        val state = ticketState(TicketDraft(), TicketInput())

        assertThat(state).isEqualTo(TicketState())
        assertThat(state.canSend).isFalse()
        assertThat(state.canAddPictures).isTrue()
    }

    @Test
    fun `blank text can't be sent`() {
        assertThat(ticketState(TicketDraft(description = " \n "), TicketInput()).canSend).isFalse()
        assertThat(ticketState(TicketDraft(description = "Broken"), TicketInput()).canSend).isTrue()
    }

    @Test
    fun `no picture can be added at the limit or while sending`() {
        val full = TicketDraft(pictures = List(MAX_PICTURES) { "content://$it" })

        assertThat(ticketState(full, TicketInput()).canAddPictures).isFalse()
        assertThat(ticketState(TicketDraft(), TicketInput(isSending = true)).canAddPictures).isFalse()
    }

    @Test
    fun `a ticket number in Arabic digits keeps the order of its parts`() {
        val arabic = Locale.forLanguageTag("ar-u-nu-arab")

        assertThat(shownTicketNumber("T-7", arabic)).isEqualTo("T\u200E-\u200E\u0667")
        assertThat(shownTicketNumber("T-7", Locale.ENGLISH)).isEqualTo("T-7")
    }
}
