package com.mohammeduzair.easypick.core.database

import android.content.Context
import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.time.Instant

private const val NAME = "migration.db"
private const val SCHEMA = "schemas/com.mohammeduzair.easypick.core.database.EasyPickDatabase/1.json"

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    /** A file as version 1 left it, built from the exported schema of that version. */
    private fun createVersion1() {
        val file = context.getDatabasePath(NAME)
        file.parentFile?.mkdirs()
        val entities = JSONObject(File(SCHEMA).readText()).getJSONObject("database").getJSONArray("entities")
        val connection = AndroidSQLiteDriver().open(file.path)
        try {
            for (index in 0 until entities.length()) {
                val entity = entities.getJSONObject(index)
                connection.execSQL(
                    entity.getString("createSql").replace("\${TABLE_NAME}", entity.getString("tableName")),
                )
            }
            connection.execSQL(
                "INSERT INTO routes VALUES (129, 'Route 129', NULL, 'DAIRY', 'NOT_SERVED', 'FREE', 2)",
            )
            connection.execSQL("INSERT INTO picks VALUES (129, 1, 4, 0, 1000)")
            connection.execSQL(
                "INSERT INTO pending_submissions VALUES (129, '101', '2026-03-14', 2000, 'PENDING', NULL)",
            )
            connection.execSQL("INSERT INTO saved_papers VALUES ('2026-03-13', 129, 1)")
            connection.execSQL("PRAGMA user_version = 1")
        } finally {
            connection.close()
        }
    }

    @Test
    fun `version 2 keeps routes, picks and waiting submissions and drops the saved papers`() =
        runTest {
            createVersion1()

            val database =
                Room
                    .databaseBuilder<EasyPickDatabase>(context, NAME)
                    .setDriver(AndroidSQLiteDriver())
                    .addMigrations(MIGRATION_1_2)
                    .build()
            try {
                assertThat(database.routeDao().observeAll().first())
                    .containsExactly(
                        RouteEntity(
                            129,
                            "Route 129",
                            null,
                            setOf(ProductGroup.DAIRY),
                            RouteStatus.NOT_SERVED,
                            RouteLock.FREE,
                            2,
                        ),
                    )
                assertThat(database.pickDao().forRoute(129))
                    .containsExactly(PickEntity(129, 1, 4, 0, Instant.fromEpochMilliseconds(1000)))
                assertThat(database.pendingSubmissionDao().find(129))
                    .isEqualTo(
                        PendingSubmissionEntity(
                            129,
                            "101",
                            LocalDate(2026, 3, 14),
                            Instant.fromEpochMilliseconds(2000),
                            SubmissionState.PENDING,
                            null,
                        ),
                    )
                val oldTables =
                    database.useReaderConnection { connection ->
                        connection.usePrepared("SELECT name FROM sqlite_master WHERE name = 'saved_papers'") {
                            it.step()
                        }
                    }
                assertThat(oldTables).isFalse()
            } finally {
                database.close()
            }
        }
}
