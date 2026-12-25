package com.mohammeduzair.easypick.core.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import kotlinx.datetime.LocalDate

/** This device's claim of a route. Reads prefer its status and lock to the ones of [RouteEntity]. */
@Entity(tableName = "route_overrides")
data class RouteOverrideEntity(
    @PrimaryKey val routeNumber: Int,
    val depotCode: String,
    val salesDate: LocalDate,
    val status: RouteStatus,
    val lock: RouteLock,
    /** The status to go back to when a claim is discarded. */
    val statusBeforeClaim: RouteStatus?,
)
