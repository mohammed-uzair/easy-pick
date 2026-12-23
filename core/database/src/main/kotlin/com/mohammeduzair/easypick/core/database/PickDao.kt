package com.mohammeduzair.easypick.core.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert

@Dao
interface PickDao {
    @Upsert
    suspend fun upsert(pick: PickEntity)

    @Query("SELECT * FROM picks WHERE routeNumber = :routeNumber ORDER BY productNumber")
    suspend fun forRoute(routeNumber: Int): List<PickEntity>

    /** A pick that was changed since these quantities were read stays. */
    @Query(
        """
        DELETE FROM picks
        WHERE routeNumber = :routeNumber AND productNumber = :productNumber
            AND crates = :crates AND pieces = :pieces
        """,
    )
    suspend fun deleteIfUnchanged(
        routeNumber: Int,
        productNumber: Int,
        crates: Int,
        pieces: Int,
    )

    @Query("DELETE FROM picks WHERE routeNumber = :routeNumber")
    suspend fun clearRoute(routeNumber: Int)

    @Query("DELETE FROM picks")
    suspend fun deleteAll()
}
