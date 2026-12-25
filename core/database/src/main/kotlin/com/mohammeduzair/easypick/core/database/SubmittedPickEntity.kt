package com.mohammeduzair.easypick.core.database

import androidx.room3.Entity
import kotlinx.datetime.LocalDate

/** A pick the server has, either sent from here or reported by a refresh. */
@Entity(tableName = "submitted_picks", primaryKeys = ["routeNumber", "productNumber"])
data class SubmittedPickEntity(
    val routeNumber: Int,
    val productNumber: Int,
    val depotCode: String,
    val salesDate: LocalDate,
    val crates: Int,
    val pieces: Int,
)
