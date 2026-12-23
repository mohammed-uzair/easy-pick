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
