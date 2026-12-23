package com.mohammeduzair.easypick.core.database

import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(entities = [DepotEntity::class, DepotSelectionEntity::class], version = 1)
abstract class EasyPickDatabase : RoomDatabase() {
    abstract fun depotDao(): DepotDao

    abstract fun depotSelectionDao(): DepotSelectionDao
}
