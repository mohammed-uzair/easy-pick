package com.mohammeduzair.easypick.core.database

import android.content.Context
import androidx.room3.Room
import androidx.room3.executeSQL
import androidx.room3.useWriterConnection
import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import kotlinx.datetime.LocalDate
import org.junit.After
import kotlin.time.Instant

/** A real database in memory, and one row of each kind to fill it with. */
open class DatabaseTest {
    protected val database =
        Room
            .inMemoryDatabaseBuilder<EasyPickDatabase>(ApplicationProvider.getApplicationContext<Context>())
            // The bundled driver has no native library for every host, this one runs under Robolectric everywhere.
            .setDriver(AndroidSQLiteDriver())
            .build()
    protected val routes = database.routeDao()
    protected val products = database.productDao()
    protected val picks = database.pickDao()
    protected val submitted = database.submittedPickDao()
    protected val overrides = database.routeOverrideDao()
    protected val pending = database.pendingSubmissionDao()
    protected val papers = database.savedPaperDao()
    protected val work = database.workDao()

    protected val today: LocalDate = LocalDate(2026, 3, 14)
    protected val now: Instant = Instant.parse("2026-03-14T08:30:00Z")

    @After
    fun close() = database.close()

    protected fun route(
        number: Int,
        status: RouteStatus = RouteStatus.NOT_SERVED,
        lock: RouteLock = RouteLock.FREE,
    ) = RouteEntity(number, "Route $number", null, setOf(ProductGroup.BAKERY, ProductGroup.DAIRY), status, lock, 2)

    protected fun product(
        routeNumber: Int,
        number: Int,
    ) = ProductEntity(
        routeNumber = routeNumber,
        number = number,
        name = "Product $number",
        nameArabic = null,
        barcode = "400$number",
        groups = setOf(ProductGroup.DAIRY),
        unitsPerCrate = 12,
        truckStock = QuantityColumns(1, 2),
        freshLoad = QuantityColumns(3, 4),
        totalStock = QuantityColumns(5, 6),
    )

    protected fun pick(
        routeNumber: Int,
        productNumber: Int,
        crates: Int,
    ) = PickEntity(routeNumber, productNumber, crates, 0, now)

    protected fun sentPick(
        routeNumber: Int,
        productNumber: Int,
        crates: Int,
        date: LocalDate = today,
        depot: String = "101",
    ) = SubmittedPickEntity(routeNumber, productNumber, depot, date, crates, 0)

    protected fun submission(
        routeNumber: Int,
        state: SubmissionState = SubmissionState.PENDING,
    ) = PendingSubmissionEntity(routeNumber, "101", today, now, state, null)

    /** Makes one statement fail from now on, to prove that the statements before it are rolled back. */
    protected suspend fun failOn(
        operation: String,
        table: String,
    ) = database.useWriterConnection {
        it.executeSQL("CREATE TRIGGER fail BEFORE $operation ON $table BEGIN SELECT RAISE(ABORT, 'no'); END")
    }

    protected suspend fun assertFails(block: suspend () -> Unit) {
        val failure =
            try {
                block()
                null
            } catch (expected: SQLiteException) {
                expected
            }
        assertThat(failure).isNotNull()
    }
}
