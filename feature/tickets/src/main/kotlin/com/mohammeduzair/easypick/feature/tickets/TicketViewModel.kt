package com.mohammeduzair.easypick.feature.tickets

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.TicketRepository
import com.mohammeduzair.easypick.core.model.NewTicket
import com.mohammeduzair.easypick.core.model.TicketType
import com.mohammeduzair.easypick.core.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

private const val KEY_TYPE = "type"
private const val KEY_DESCRIPTION = "description"
private const val KEY_PICTURES = "pictures"
private const val KEY_NUMBER = "number"
private const val KEY_IDEMPOTENCY = "idempotencyKey"

/** What must survive process death: the form, and the number once the ticket exists. */
internal data class TicketDraft(
    val type: TicketType = TicketType.BUG,
    val description: String = "",
    val pictures: List<String> = emptyList(),
    val ticketNumber: String? = null,
)

/** A running or failed send. A call doesn't survive process death, so this isn't saved. */
internal data class TicketInput(
    val isSending: Boolean = false,
    val error: AppError? = null,
)

internal fun ticketState(
    draft: TicketDraft,
    input: TicketInput,
) = TicketState(
    type = draft.type,
    description = draft.description,
    pictures = draft.pictures.toImmutableList(),
    isSending = input.isSending,
    error = input.error,
    ticketNumber = draft.ticketNumber,
)

@HiltViewModel
internal class TicketViewModel
    @Inject
    constructor(
        private val repository: TicketRepository,
        private val savedState: SavedStateHandle,
        private val pictureAccess: PictureAccess,
    ) : MviViewModel<TicketState, TicketIntent, TicketEffect>() {
        private val input = MutableStateFlow(TicketInput())
        private var isClosed = false

        private val draft =
            combine(
                savedState.getStateFlow(KEY_TYPE, TicketType.BUG.name),
                savedState.getStateFlow(KEY_DESCRIPTION, ""),
                savedState.getStateFlow(KEY_PICTURES, ArrayList<String>()),
                savedState.getStateFlow<String?>(KEY_NUMBER, null),
            ) { type, description, pictures, number ->
                TicketDraft(TicketType.valueOf(type), description, pictures, number)
            }

        override val state: StateFlow<TicketState> =
            combine(draft, input, ::ticketState).asState(ticketState(savedDraft(), input.value))

        init {
            // Also clears what a form left behind earlier: its draft is gone, its grants are not.
            releaseUnusedPictures()
        }

        override fun onIntent(intent: TicketIntent) {
            when (intent) {
                TicketIntent.SendClicked, TicketIntent.RetryClicked -> {
                    send()
                }

                TicketIntent.DoneClicked -> {
                    close()
                }

                is TicketIntent.TypeSelected -> {
                    edit { savedState[KEY_TYPE] = intent.type.name }
                }

                is TicketIntent.DescriptionChanged -> {
                    edit {
                        savedState[KEY_DESCRIPTION] =
                            intent.text.take(MAX_DESCRIPTION_LENGTH)
                    }
                }

                is TicketIntent.PicturesPicked -> {
                    edit { attach(intent.addresses) }
                }

                is TicketIntent.PictureRemoved -> {
                    edit { savePictures(savedDraft().pictures - intent.address) }
                }
            }
        }

        private fun savedDraft() =
            TicketDraft(
                type = TicketType.valueOf(savedState[KEY_TYPE] ?: TicketType.BUG.name),
                description = savedState[KEY_DESCRIPTION] ?: "",
                pictures = savedState.get<ArrayList<String>>(KEY_PICTURES).orEmpty(),
                ticketNumber = savedState[KEY_NUMBER],
            )

        /** The form is locked while it is being sent: a change would be lost on success. */
        private fun edit(change: () -> Unit) {
            if (input.value.isSending) return
            val before = savedDraft()
            change()
            // A changed form is another ticket: the server would answer the old key with the old one.
            if (savedDraft() != before) savedState.remove<String>(KEY_IDEMPOTENCY)
        }

        private fun attach(addresses: List<String>) {
            val all = (savedDraft().pictures + addresses).distinct()
            pictureAccess.keep(addresses)
            savePictures(all.take(MAX_PICTURES))
            if (all.size > MAX_PICTURES) sendEffect(TicketEffect.PictureLimitReached)
        }

        private fun savePictures(pictures: List<String>) {
            savedState[KEY_PICTURES] = ArrayList(pictures)
            releaseUnusedPictures()
        }

        /** A sent ticket needs no picture any more. */
        private fun releaseUnusedPictures() {
            val draft = savedDraft()
            pictureAccess.releaseAllExcept(if (draft.ticketNumber == null) draft.pictures else emptyList())
        }

        private fun send() {
            val form = savedDraft()
            if (input.value.isSending || form.ticketNumber != null || form.description.isBlank()) return
            // Set before launching: a second tap arrives before the coroutine has run.
            input.update { TicketInput(isSending = true) }
            viewModelScope.launch {
                val ticket = NewTicket(form.type, form.description.trim(), form.pictures, idempotencyKey())
                when (val outcome = repository.create(ticket)) {
                    is Outcome.Success -> {
                        savedState[KEY_NUMBER] = outcome.value.value
                        releaseUnusedPictures()
                        input.update { TicketInput() }
                    }

                    is Outcome.Failure -> {
                        input.update { TicketInput(error = outcome.error) }
                    }
                }
            }
        }

        private fun idempotencyKey(): String =
            savedState[KEY_IDEMPOTENCY]
                ?: UUID.randomUUID().toString().also { savedState[KEY_IDEMPOTENCY] = it }

        private fun close() {
            if (isClosed || savedDraft().ticketNumber == null) return
            isClosed = true
            sendEffect(TicketEffect.Close)
        }
    }
