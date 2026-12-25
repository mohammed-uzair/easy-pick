package com.mohammeduzair.easypick.core.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.mohammeduzair.easypick.core.domain.SubmissionState
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** The outbox: at most one submission per route waits to be sent. */
@Entity(tableName = "pending_submissions")
data class PendingSubmissionEntity(
    @PrimaryKey val routeNumber: Int,
    val depotCode: String,
    val salesDate: LocalDate,
    val createdAt: Instant,
    val state: SubmissionState,
    /** The error code of the server, only for a failed submission. */
    val errorCode: String?,
)
