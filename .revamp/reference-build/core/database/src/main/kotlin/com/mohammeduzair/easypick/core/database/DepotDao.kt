package com.mohammeduzair.easypick.core.database

import androidx.room3.Dao
import androidx.room3.Embedded
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.mohammeduzair.easypick.core.model.SelectionState
import kotlinx.coroutines.flow.Flow

data class DepotWithSelection(
    @Embedded val depot: DepotEntity,
    val selectionState: SelectionState?,
)

@Dao
interface DepotDao {
    @Query(
        """
        SELECT d.*, s.state AS selectionState
        FROM depots d
        LEFT JOIN depot_selections s ON s.depotCode = d.code
        ORDER BY d.code
        """,
    )
    fun observeAll(): Flow<List<DepotWithSelection>>

    /** Not `@Insert(onConflict = REPLACE)`: that deletes the old row first, and cascades with it. */
    @Upsert
    suspend fun upsertAll(depots: List<DepotEntity>)

    @Query("DELETE FROM depots WHERE code NOT IN (:keep)")
    suspend fun deleteMissing(keep: List<String>)

    /** An empty list is a valid answer from the server and clears the table. */
    @Transaction
    suspend fun replaceAll(depots: List<DepotEntity>) {
        upsertAll(depots)
        deleteMissing(depots.map { it.code })
    }
}
