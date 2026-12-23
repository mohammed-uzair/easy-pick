package com.mohammeduzair.easypick.feature.tickets

import androidx.compose.runtime.Immutable
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.model.TicketType
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

internal const val MAX_DESCRIPTION_LENGTH = 1000
internal const val MAX_PICTURES = 6

/** The defaults are the first frame. */
@Immutable
internal data class TicketState(
    val type: TicketType = TicketType.BUG,
    val description: String = "",
    /** Content addresses of the attached pictures. */
    val pictures: ImmutableList<String> = persistentListOf(),
    val isSending: Boolean = false,
    /** The last send failed. */
    val error: AppError? = null,
    /** Set once the ticket is created. */
    val ticketNumber: String? = null,
) {
    val canSend: Boolean get() = description.isNotBlank()
    val canAddPictures: Boolean get() = !isSending && pictures.size < MAX_PICTURES
}

/** What the screen needs from its host and can't express as an intent to the ViewModel. */
@Immutable
internal data class TicketActions(
    val onBack: () -> Unit = {},
    val onPickPictures: () -> Unit = {},
)

internal sealed interface TicketIntent {
    data class TypeSelected(
        val type: TicketType,
    ) : TicketIntent

    data class DescriptionChanged(
        val text: String,
    ) : TicketIntent

    data class PicturesPicked(
        val addresses: List<String>,
    ) : TicketIntent

    data class PictureRemoved(
        val address: String,
    ) : TicketIntent

    data object SendClicked : TicketIntent

    data object RetryClicked : TicketIntent

    data object DoneClicked : TicketIntent
}

internal sealed interface TicketEffect {
    data object PictureLimitReached : TicketEffect

    data object Close : TicketEffect
}
