package com.mohammeduzair.easypick.core.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** Server data. A refresh replaces it. */
@Entity(tableName = "depots")
data class DepotEntity(
    @PrimaryKey val code: String,
    val name: String,
)
