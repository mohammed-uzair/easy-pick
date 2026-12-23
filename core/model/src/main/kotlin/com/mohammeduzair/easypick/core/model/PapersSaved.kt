package com.mohammeduzair.easypick.core.model

import java.time.LocalDate

data class PapersSaved(
    val total: Long,
    val days: List<DailyPapersSaved>,
)

data class DailyPapersSaved(
    val date: LocalDate,
    val sheets: Long,
)
