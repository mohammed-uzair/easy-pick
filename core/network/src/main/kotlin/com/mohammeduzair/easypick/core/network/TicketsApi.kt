package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.network.dto.TicketDto
import com.mohammeduzair.easypick.core.network.dto.TicketNumberDto
import okhttp3.MultipartBody
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

internal interface TicketsApi {
    @Multipart
    @POST("tickets")
    suspend fun create(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Part("ticket") ticket: TicketDto,
        @Part files: List<MultipartBody.Part>,
    ): TicketNumberDto
}
