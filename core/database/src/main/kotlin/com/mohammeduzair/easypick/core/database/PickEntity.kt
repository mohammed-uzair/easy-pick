package com.mohammeduzair.easypick.core.database

import androidx.room3.Entity
import kotlin.time.Instant

/**
 * What the user picked and has not sent yet. It has no foreign key on purpose:
 * a refresh of routes or products must never delete it.
 */
@Entity(tableName = "picks", primaryKeys = ["routeNumber", "productNumber"])
data class PickEntity(
    val routeNumber: Int,
    val productNumber: Int,
    val crates: Int,
    val pieces: Int,
    val updatedAt: Instant,
)
