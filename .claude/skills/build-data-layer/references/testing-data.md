# Testing the database and repositories

## Contents
- SQLite in unit tests
- DAO tests
- Fakes
- Repository tests

## SQLite in unit tests
Run under Robolectric with `AndroidSQLiteDriver`. It comes with the Room runtime, needs no extra dependency and ships native code for macOS and Linux hosts. `sqlite-bundled-jvm` does not work: it has no library for Intel Macs. The test properties file keeps Robolectric from starting the Hilt application.

`core/database/src/test/resources/robolectric.properties`
```properties
sdk=36
application=android.app.Application
```

The module build files already list the test dependencies; keep them, and add only what the room and sync references name.

## DAO tests
The trigger makes the second statement of the transaction fail, which proves that the first one is rolled back.

`core/database/src/test/kotlin/com/mohammeduzair/easypick/core/database/DepotDaoTest.kt`
```kotlin
package com.mohammeduzair.easypick.core.database

import android.content.Context
import androidx.room3.Room
import androidx.room3.executeSQL
import androidx.room3.useWriterConnection
import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.SelectionState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DepotDaoTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder<EasyPickDatabase>(ApplicationProvider.getApplicationContext<Context>())
            // The bundled driver has no native library for every host, this one runs under Robolectric everywhere.
            .setDriver(AndroidSQLiteDriver())
            .build()
    private val depots = database.depotDao()
    private val selections = database.depotSelectionDao()

    private val north = DepotEntity("101", "North Gate")
    private val harbour = DepotEntity("210", "Harbour")

    @After
    fun close() = database.close()

    @Test
    fun `replace all removes only the missing rows and updates the kept ones`() =
        runTest {
            depots.replaceAll(listOf(north, harbour))

            depots.replaceAll(listOf(north.copy(name = "North Gate 2")))

            assertThat(stored()).containsExactly(north.copy(name = "North Gate 2"))
        }

    @Test
    fun `replace all with an empty list clears the table`() =
        runTest {
            depots.replaceAll(listOf(north, harbour))

            depots.replaceAll(emptyList())

            assertThat(stored()).isEmpty()
        }

    @Test
    fun `selection survives a refresh that drops its depot`() =
        runTest {
            depots.replaceAll(listOf(north, harbour))
            selections.upsert(DepotSelectionEntity("210", SelectionState.PENDING))

            depots.replaceAll(listOf(north))
            depots.replaceAll(listOf(north, harbour))

            assertThat(selections.find("210")).isEqualTo(DepotSelectionEntity("210", SelectionState.PENDING))
            assertThat(
                depots
                    .observeAll()
                    .first()
                    .last()
                    .selectionState,
            ).isEqualTo(SelectionState.PENDING)
        }

    @Test
    fun `replace all changes nothing when one of its steps fails`() =
        runTest {
            depots.replaceAll(listOf(north, harbour))
            database.useWriterConnection {
                it.executeSQL("CREATE TRIGGER no_delete BEFORE DELETE ON depots BEGIN SELECT RAISE(ABORT, 'no'); END")
            }

            val failure =
                try {
                    depots.replaceAll(listOf(north.copy(name = "North Gate 2")))
                    null
                } catch (e: SQLiteException) {
                    e
                }

            assertThat(failure).isNotNull()
            assertThat(stored()).containsExactly(north, harbour)
        }

    private suspend fun stored() = depots.observeAll().first().map { it.depot }
}
```

## Fakes
`core/data/src/test/kotlin/com/mohammeduzair/easypick/core/data/Fakes.kt`
```kotlin
package com.mohammeduzair.easypick.core.data

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.mohammeduzair.easypick.core.database.EasyPickDatabase
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.Depot
import com.mohammeduzair.easypick.core.network.DepotRemoteDataSource

internal fun inMemoryDatabase(): EasyPickDatabase =
    Room
        .inMemoryDatabaseBuilder<EasyPickDatabase>(ApplicationProvider.getApplicationContext<Context>())
        .setDriver(AndroidSQLiteDriver()) // see DepotDaoTest in :core:database
        .build()

internal class FakeDepotRemoteDataSource : DepotRemoteDataSource {
    var depotsResult: Outcome<List<Depot>> = Outcome.Success(emptyList())
    var selectResult: Outcome<Unit> = Outcome.Success(Unit)
    val selected = mutableListOf<String>()

    override suspend fun depots() = depotsResult

    override suspend fun select(code: String): Outcome<Unit> {
        selected += code
        return selectResult
    }
}

internal class RecordingScheduler : SelectionScheduler {
    val scheduled = mutableListOf<String>()

    override fun schedule(depotCode: String) {
        scheduled += depotCode
    }
}
```

## Repository tests
`core/data/src/test/kotlin/com/mohammeduzair/easypick/core/data/OfflineFirstDepotRepositoryTest.kt` (excerpt)
```kotlin
@RunWith(AndroidJUnit4::class)
class OfflineFirstDepotRepositoryTest {
    private val database = inMemoryDatabase()
    private val remote = FakeDepotRemoteDataSource()
    private val scheduler = RecordingScheduler()
    private val repository =
        OfflineFirstDepotRepository(database.depotDao(), database.depotSelectionDao(), remote, scheduler)

    private val north = Depot("101", "North Gate")
    private val harbour = Depot("210", "Harbour")

    @After
    fun close() = database.close()

    @Test
    fun `list is empty first and then shows what a refresh stored`() =
        runTest {
            remote.depotsResult = Outcome.Success(listOf(north, harbour))

            repository.depots.test {
                assertThat(awaitItem()).isEmpty()
                assertThat(repository.refresh()).isEqualTo(Outcome.Success(Unit))
                assertThat(awaitItem()).containsExactly(north, harbour).inOrder()
            }
        }

    @Test
    fun `selection is saved and scheduled without the server`() =
        runTest {
            givenStored(north)

            assertThat(repository.select("101")).isEqualTo(Outcome.Success(Unit))

            assertThat(
                repository.depots
                    .first()
                    .single()
                    .selection,
            ).isEqualTo(SelectionState.PENDING)
            assertThat(scheduler.scheduled).containsExactly("101")
            assertThat(remote.selected).isEmpty()
        }

    @Test
    fun `refresh keeps the local selection`() =
        runTest {
            givenStored(north)
            repository.select("101")

            remote.depotsResult = Outcome.Success(listOf(north.copy(name = "North Gate 2"), harbour))
            repository.refresh()

            assertThat(repository.depots.first())
                .containsExactly(Depot("101", "North Gate 2", SelectionState.PENDING), harbour)
                .inOrder()
        }

    @Test
    fun `failed refresh keeps the list and reports the error`() =
        runTest {
            givenStored(north, harbour)
            remote.depotsResult = Outcome.Failure(AppError.Offline)

            assertThat(repository.refresh()).isEqualTo(Outcome.Failure(AppError.Offline))

            assertThat(repository.depots.first()).containsExactly(north, harbour).inOrder()
        }

    private suspend fun givenStored(vararg depots: Depot) {
        remote.depotsResult = Outcome.Success(depots.toList())
        repository.refresh()
    }
}
```
