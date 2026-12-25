package com.mohammeduzair.easypick.core.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.datetime.LocalDate

@Dao
interface SubmittedPickDao {
    @Upsert
    suspend fun upsertAll(picks: List<SubmittedPickEntity>)

    /** For the picks a refresh reports while some are unsent: what was sent from here wins. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(picks: List<SubmittedPickEntity>)

    @Query("SELECT * FROM submitted_picks WHERE routeNumber = :routeNumber ORDER BY productNumber")
    suspend fun forRoute(routeNumber: Int): List<SubmittedPickEntity>

    @Query("DELETE FROM submitted_picks WHERE routeNumber = :routeNumber")
    suspend fun clearRoute(routeNumber: Int)

    /** A route with a submission still waiting keeps its rows. */
    @Query(
        """
        DELETE FROM submitted_picks
        WHERE (depotCode != :depotCode OR salesDate != :salesDate)
            AND routeNumber NOT IN (SELECT routeNumber FROM pending_submissions)
        """,
    )
    suspend fun deleteOtherWorkDays(
        depotCode: String,
        salesDate: LocalDate,
    )

    @Query("DELETE FROM submitted_picks")
    suspend fun deleteAll()
}
