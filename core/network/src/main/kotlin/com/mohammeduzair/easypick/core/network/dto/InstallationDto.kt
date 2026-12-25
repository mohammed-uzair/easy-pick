package com.mohammeduzair.easypick.core.network.dto

import kotlinx.serialization.Serializable

/** The answer to a registration. Not a data class, so that the token never ends up in a printed text. */
@Serializable
internal class InstallationDto(
    val token: String,
)
