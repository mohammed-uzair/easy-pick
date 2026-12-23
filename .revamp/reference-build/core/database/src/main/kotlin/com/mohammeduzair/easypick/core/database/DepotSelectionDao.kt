package com.mohammeduzair.easypick.core.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.mohammeduzair.easypick.core.model.SelectionState

@Dao
interface DepotSelectionDao {
    @Query("SELECT * FROM depot_selections WHERE depotCode = :depotCode")
    suspend fun find(depotCode: String): DepotSelectionEntity?

    @Upsert
    suspend fun upsert(selection: DepotSelectionEntity)

    @Query("UPDATE depot_selections SET state = :state, errorCode = :errorCode WHERE depotCode = :depotCode")
    suspend fun updateState(
        depotCode: String,
        state: SelectionState,
        errorCode: String? = null,
    )
}
