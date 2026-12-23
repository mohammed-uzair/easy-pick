package com.mohammeduzair.easypick.core.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.mohammeduzair.easypick.core.model.SelectionState

/**
 * What the user did, and whether the server knows yet. It has no foreign key to [DepotEntity] on purpose:
 * a refresh must never delete it, not even when its depot disappears for a while.
 */
@Entity(tableName = "depot_selections")
data class DepotSelectionEntity(
    @PrimaryKey val depotCode: String,
    val state: SelectionState,
    val errorCode: String? = null,
)
