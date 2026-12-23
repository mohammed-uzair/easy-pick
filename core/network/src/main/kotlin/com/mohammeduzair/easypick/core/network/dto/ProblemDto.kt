package com.mohammeduzair.easypick.core.network.dto

import kotlinx.serialization.Serializable

/** The problem+json error body. Only `code` is read; the other fields are meant for logs. */
@Serializable
internal data class ProblemDto(
    val code: String? = null,
)
