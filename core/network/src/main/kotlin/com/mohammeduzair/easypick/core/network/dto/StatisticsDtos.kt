package com.mohammeduzair.easypick.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class PapersSavedDto(
    val total: Long,
    val days: List<DailyPapersSavedDto>,
)

@Serializable
internal data class DailyPapersSavedDto(
    val date: String,
    val sheets: Long,
)
