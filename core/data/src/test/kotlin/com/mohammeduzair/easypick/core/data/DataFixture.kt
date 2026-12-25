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
import com.mohammeduzair.easypick.core.mockapi.ApiCall
import com.mohammeduzair.easypick.core.mockapi.MockApi
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.network.RemoteDataSources
import com.mohammeduzair.easypick.core.testing.testProduct
import com.mohammeduzair.easypick.core.testing.testRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

internal val TODAY: LocalDate = LocalDate.parse("2026-12-23")
internal const val ROUTE = 140

/** What a test compares of a request for the data of a work day. */
internal fun ApiCall.asked() = Triple(endpoint, depotCode, query["date"])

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

/** The repositories over a real in-memory database, with a mock API, a fake for picking and a scheduler. */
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
    val remotePicks = FakePickRemote(calls)
    val scheduler = RecordingScheduler(calls)
    val source = FakeSettingsDataSource(settings)
    val events = mutableListOf<AnalyticsEvent>()
    val api = MockApi()
    private val remote = RemoteDataSources(api.baseUrl, "2.0.0", Duration.ofSeconds(5))

    private val scope = CoroutineScope(UnconfinedTestDispatcher())
    val cached = CachedSettings(source, scope)

    val guard = WorkDayGuard(cached, clock)

    val routes =
        OfflineFirstRouteRepository(database, remote.routes, remotePicks, cached, scheduler, guard)
    val picking = OfflineFirstPickingRepository(database, remotePicks, routes, guard, scheduler, clock)
    val statistics = DefaultStatisticsRepository(remote.statistics, database.savedPaperDao(), cached, clock)
    val settingsRepository =
        DefaultSettingsRepository(source, cached, database.workDao(), remotePicks, scheduler, guard)

    fun close() {
        scope.cancel()
        database.close()
        api.close()
    }

    /** A route list and the products of [ROUTE], stored by refreshing them. */
    suspend fun givenStored(
        route: Route = testRoute(ROUTE),
        products: List<Product> = listOf(testProduct(1001), testProduct(1002)),
    ) {
        api.setRoutes(listOf(route))
        routes.refreshRoutes()
        remotePicks.productsResult = Outcome.Success(products)
        picking.refreshProducts(route.number)
        calls.clear()
        api.clearCalls()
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
