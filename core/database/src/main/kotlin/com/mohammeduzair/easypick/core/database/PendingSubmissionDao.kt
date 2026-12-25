package com.mohammeduzair.easypick.core.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.mohammeduzair.easypick.core.domain.SubmissionState
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

@Dao
interface PendingSubmissionDao {
    @Query("SELECT * FROM pending_submissions ORDER BY routeNumber")
    fun observeAll(): Flow<List<PendingSubmissionEntity>>

    @Query("SELECT * FROM pending_submissions WHERE routeNumber = :routeNumber")
    suspend fun find(routeNumber: Int): PendingSubmissionEntity?

    @Upsert
    suspend fun upsert(submission: PendingSubmissionEntity)

    @Query("UPDATE pending_submissions SET state = :state, errorCode = :errorCode WHERE routeNumber = :routeNumber")
    suspend fun updateState(
        routeNumber: Int,
        state: SubmissionState,
        errorCode: String?,
    )

    /** A newer submission of the route stays. */
    @Query("DELETE FROM pending_submissions WHERE routeNumber = :routeNumber AND createdAt = :createdAt")
    suspend fun deleteIfCreatedAt(
        routeNumber: Int,
        createdAt: Instant,
    )

    @Query("DELETE FROM pending_submissions WHERE routeNumber = :routeNumber")
    suspend fun delete(routeNumber: Int)

    @Query("DELETE FROM pending_submissions")
    suspend fun deleteAll()
}
