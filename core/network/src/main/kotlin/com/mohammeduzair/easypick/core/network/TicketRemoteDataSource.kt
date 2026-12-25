package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.NewTicket
import com.mohammeduzair.easypick.core.model.TicketNumber
import com.mohammeduzair.easypick.core.model.TicketType
import com.mohammeduzair.easypick.core.network.di.AppVersion
import com.mohammeduzair.easypick.core.network.dto.TicketDto
import com.mohammeduzair.easypick.core.network.dto.TicketTypeDto
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

/** The content of one attachment. */
class TicketFile(
    val name: String,
    val mimeType: String,
    val bytes: ByteArray,
)

fun interface TicketRemoteDataSource {
    /** Sends [files] as the attachments; the addresses in [ticket] are not read here. */
    suspend fun create(
        ticket: NewTicket,
        files: List<TicketFile>,
    ): Outcome<TicketNumber>
}

internal class RetrofitTicketDataSource
    @Inject
    constructor(
        private val api: TicketsApi,
        private val json: Json,
        @AppVersion private val appVersion: String,
    ) : TicketRemoteDataSource {
        override suspend fun create(
            ticket: NewTicket,
            files: List<TicketFile>,
        ): Outcome<TicketNumber> {
            val body = TicketDto(ticket.type.toDto(), ticket.description, appVersion)
            return safeApiCall(json) {
                TicketNumber(api.create(ticket.idempotencyKey, body, files.map { it.toPart() }).ticketNumber)
            }
        }
    }

private fun TicketFile.toPart(): MultipartBody.Part =
    MultipartBody.Part.createFormData("files", name, bytes.toRequestBody(mimeType.toMediaTypeOrNull()))

private fun TicketType.toDto(): TicketTypeDto =
    when (this) {
        TicketType.BUG -> TicketTypeDto.BUG
        TicketType.CRASH -> TicketTypeDto.CRASH
        TicketType.FEATURE -> TicketTypeDto.FEATURE
        TicketType.FEEDBACK -> TicketTypeDto.FEEDBACK
        TicketType.UI_FIX -> TicketTypeDto.UI_FIX
    }
