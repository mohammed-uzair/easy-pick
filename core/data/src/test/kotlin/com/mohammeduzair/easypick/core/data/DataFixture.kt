package com.mohammeduzair.easypick.core.data

import android.content.Context
import androidx.room3.Room
import androidx.room3.executeSQL
import androidx.room3.useWriterConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.mohammeduzair.easypick.core.analytics.AnalyticsEvent
import com.mohammeduzair.easypick.core.database.EasyPickDatabase
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.testing.testProduct
import com.mohammeduzair.easypick.core.testing.testRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

internal val TODAY: LocalDate = LocalDate.parse("2026-12-23")
internal const val ROUTE = 140

/** Stands still, and tells a test when the time is read. */
internal class HookedClock(
    private val now: Instant = Instant.parse("2026-12-23T10:00:00Z"),
) : Clock() {
    var onRead: () -> Unit = {}

    override fun instant(): Instant {
        onRead()
        return now
    }

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}

/** The repositories over a real in-memory database, with a fake server and scheduler. */
internal class DataFixture(
    settings: AppSettings? = AppSettings(),
) {
    val database: EasyPickDatabase =
        Room
            .inMemoryDatabaseBuilder<EasyPickDatabase>(ApplicationProvider.getApplicationContext<Context>())
            .setDriver(AndroidSQLiteDriver()) // the bundled driver has no native library for every host
            .build()

    val clock = HookedClock()
    val calls = mutableListOf<Call>()
    val remoteRoutes = FakeRouteRemote(calls)
    val remotePicks = FakePickRemote(calls)
    val remoteStatistics = FakeStatisticsRemote()
    val scheduler = RecordingScheduler(calls)
    val source = FakeSettingsDataSource(settings)
    val events = mutableListOf<AnalyticsEvent>()

    private val scope = CoroutineScope(UnconfinedTestDispatcher())
    val cached = CachedSettings(source, scope)

    val guard = WorkDayGuard(cached, clock)

    val routes =
        OfflineFirstRouteRepository(database, remoteRoutes, remotePicks, cached, scheduler, guard)
    val picking = OfflineFirstPickingRepository(database, remotePicks, routes, guard, scheduler, clock)
    val statistics = DefaultStatisticsRepository(remoteStatistics, database.savedPaperDao(), cached, clock)
    val settingsRepository =
        DefaultSettingsRepository(source, cached, database.workDao(), remotePicks, scheduler, guard)

    fun close() {
        scope.cancel()
        database.close()
    }

    /** A route list and the products of [ROUTE], stored by refreshing them. */
    suspend fun givenStored(
        route: Route = testRoute(ROUTE),
        products: List<Product> = listOf(testProduct(1001), testProduct(1002)),
    ) {
        remoteRoutes.routesResult = Outcome.Success(listOf(route))
        routes.refreshRoutes()
        remotePicks.productsResult = Outcome.Success(products)
        picking.refreshProducts(route.number)
        calls.clear()
    }

    suspend fun failDeletesAndInserts(
        table: String,
        operation: String,
    ) {
        database.useWriterConnection {
            it.executeSQL(
                "CREATE TRIGGER fail BEFORE $operation ON $table BEGIN SELECT RAISE(ABORT, 'no'); END",
            )
        }
    }

    fun worker(routeNumber: Int = ROUTE): SubmitPicksWorker =
        TestListenableWorkerBuilder<SubmitPicksWorker>(
            context = ApplicationProvider.getApplicationContext<Context>(),
            inputData = workDataOf(SubmitPicksWorker.KEY_ROUTE_NUMBER to routeNumber),
        ).setWorkerFactory(
            object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ): ListenableWorker =
                    SubmitPicksWorker(appContext, workerParameters, database, remotePicks, cached) { events += it }
            },
        ).build()
}
