# Room 3

## Contents
- Module build file
- Server data and user data
- DAOs
- Database and Hilt module

## Module build file
The room convention plugin adds the runtime, the bundled driver, KSP and schema export to `schemas/`.

`core/database/build.gradle.kts` already exists with its plugins and modules. Keep every one of them; never replace the file. Check this line is there and add it if not:
```kotlin
    api(libs.androidx.room3.runtime) // the database class is public and extends RoomDatabase
```

## Server data and user data
`core/database/src/main/kotlin/com/mohammeduzair/easypick/core/database/DepotEntity.kt`
```kotlin
package com.mohammeduzair.easypick.core.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** Server data. A refresh replaces it. */
@Entity(tableName = "depots")
data class DepotEntity(
    @PrimaryKey val code: String,
    val name: String,
)
```

`core/database/src/main/kotlin/com/mohammeduzair/easypick/core/database/DepotSelectionEntity.kt`
```kotlin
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
```

## DAOs
The join gives the screen server data and local state in one Flow. `replaceAll` upserts, then deletes what is missing, so kept rows are never deleted.

`core/database/src/main/kotlin/com/mohammeduzair/easypick/core/database/DepotDao.kt`
```kotlin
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
```

`core/database/src/main/kotlin/com/mohammeduzair/easypick/core/database/DepotSelectionDao.kt`
```kotlin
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
```

A transaction that spans several tables (submit, worker success) can live in one DAO, because a DAO may query any table of the database.

## Database and Hilt module
`core/database/src/main/kotlin/com/mohammeduzair/easypick/core/database/EasyPickDatabase.kt`
```kotlin
package com.mohammeduzair.easypick.core.database

import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(entities = [DepotEntity::class, DepotSelectionEntity::class], version = 1)
abstract class EasyPickDatabase : RoomDatabase() {
    abstract fun depotDao(): DepotDao

    abstract fun depotSelectionDao(): DepotSelectionDao
}
```

`core/database/src/main/kotlin/com/mohammeduzair/easypick/core/database/di/DatabaseModule.kt`
```kotlin
package com.mohammeduzair.easypick.core.database.di

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.mohammeduzair.easypick.core.database.DepotDao
import com.mohammeduzair.easypick.core.database.DepotSelectionDao
import com.mohammeduzair.easypick.core.database.EasyPickDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {
    @Provides
    @Singleton
    fun database(
        @ApplicationContext context: Context,
    ): EasyPickDatabase =
        Room
            .databaseBuilder<EasyPickDatabase>(context, "easypick.db")
            .setDriver(BundledSQLiteDriver())
            .build()

    @Provides
    fun depotDao(database: EasyPickDatabase): DepotDao = database.depotDao()

    @Provides
    fun depotSelectionDao(database: EasyPickDatabase): DepotSelectionDao = database.depotSelectionDao()
}
```
