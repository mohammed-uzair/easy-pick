package com.mohammeduzair.easypick.core.database

import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(
    entities = [
        RouteEntity::class,
        ProductEntity::class,
        PickEntity::class,
        SubmittedPickEntity::class,
        RouteOverrideEntity::class,
        PendingSubmissionEntity::class,
    ],
    version = 2,
)
@ColumnTypeConverters(Converters::class)
abstract class EasyPickDatabase : RoomDatabase() {
    abstract fun routeDao(): RouteDao

    abstract fun productDao(): ProductDao

    abstract fun pickDao(): PickDao

    abstract fun submittedPickDao(): SubmittedPickDao

    abstract fun routeOverrideDao(): RouteOverrideDao

    abstract fun pendingSubmissionDao(): PendingSubmissionDao

    abstract fun workDao(): WorkDao
}
