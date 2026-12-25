package com.mohammeduzair.easypick.core.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.datetime.LocalDate

@Dao
interface RouteOverrideDao {
    @Query("SELECT * FROM route_overrides WHERE routeNumber = :routeNumber")
    suspend fun find(routeNumber: Int): RouteOverrideEntity?

    @Upsert
    suspend fun upsert(routeOverride: RouteOverrideEntity)

    @Query("DELETE FROM route_overrides WHERE routeNumber = :routeNumber")
    suspend fun delete(routeNumber: Int)

    /** A route with a submission still waiting keeps its row. */
    @Query(
        """
        DELETE FROM route_overrides
        WHERE (depotCode != :depotCode OR salesDate != :salesDate)
            AND routeNumber NOT IN (SELECT routeNumber FROM pending_submissions)
        """,
    )
    suspend fun deleteOtherWorkDays(
        depotCode: String,
        salesDate: LocalDate,
    )

    @Query("DELETE FROM route_overrides")
    suspend fun deleteAll()
}
