package com.mohammeduzair.easypick.core.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert

@Dao
interface SavedPaperDao {
    @Upsert
    suspend fun upsert(paper: SavedPaperEntity)

    @Query("SELECT * FROM saved_papers ORDER BY date, routeNumber")
    suspend fun all(): List<SavedPaperEntity>
}
