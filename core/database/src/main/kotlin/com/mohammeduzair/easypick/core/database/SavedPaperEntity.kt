package com.mohammeduzair.easypick.core.database

import androidx.room3.Entity
import kotlinx.datetime.LocalDate

/** Printed sheets that a submitted route made unnecessary. */
@Entity(tableName = "saved_papers", primaryKeys = ["date", "routeNumber"])
data class SavedPaperEntity(
    val date: LocalDate,
    val routeNumber: Int,
    val sheets: Int,
)
