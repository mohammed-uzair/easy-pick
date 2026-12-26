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
import com.mohammeduzair.easypick.core.mockapi.ApiCall
import com.mohammeduzair.easypick.core.mockapi.Endpoint
import com.mohammeduzair.easypick.core.mockapi.MockApi
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.network.RemoteDataSources
import com.mohammeduzair.easypick.core.testclock.TEST_ZONE
import com.mohammeduzair.easypick.core.testclock.TestClock
import com.mohammeduzair.easypick.core.testing.testProduct
import com.mohammeduzair.easypick.core.testing.testRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.LocalDate
import org.json.JSONObject
import java.util.concurrent.CountDownLatch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal val TODAY: LocalDate = LocalDate.parse("2026-12-23")
internal const val ROUTE = 140
internal val WORK_DAY = WorkDay("101", TODAY)

/** What a test compares of a request for the data of a work day. */
internal fun ApiCall.asked() = Triple(endpoint, depotCode, query["date"])

/** The amounts in the body of a submit, by product number. */
internal fun ApiCall.sentPicks(): Map<Int, Quantity> {
    val picks = JSONObject(body).getJSONArray("picks")
    return (0 until picks.length()).map(picks::getJSONObject).associate {
        it.getInt("productNumber") to Quantity(it.getInt("crates"), it.getInt("pieces"))
    }
}

/** The repositories over a real in-memory database, with a mock API and a fake scheduler. */
internal class DataFixture(
    settings: AppSettings? = AppSettings(),
    readTimeout: Duration = 5.seconds,
) {
    val database: EasyPickDatabase =
        Room
            .inMemoryDatabaseBuilder<EasyPickDatabase>(ApplicationProvider.getApplicationContext<Context>())
            .setDriver(AndroidSQLiteDriver()) // the bundled driver has no native library for every host
            .build()

    val clock = TestClock()
    val scheduler = RecordingScheduler()
    val source = FakeSettingsDataSource(settings)
    val events = mutableListOf<AnalyticsEvent>()
    val api = MockApi()
    val remote = RemoteDataSources(api.baseUrl, "2.0.0", readTimeout)
    private val unanswered = CountDownLatch(1)

    private val scope = CoroutineScope(UnconfinedTestDispatcher())
    val cached = CachedSettings(source, scope)

    val guard = WorkDayGuard(cached, clock, TEST_ZONE)

    val routes =
        OfflineFirstRouteRepository(database, remote.routes, remote.picks, cached, scheduler, guard)
    val picking = OfflineFirstPickingRepository(database, remote.picks, routes, guard, scheduler, clock)
    val statistics = DefaultStatisticsRepository(remote.statistics, cached, clock, TEST_ZONE)
    val settingsRepository =
        DefaultSettingsRepository(source, cached, database.workDao(), remote.picks, scheduler, guard)

    fun close() {
        unanswered.countDown() // before the server, which waits for the calls it still holds
        scope.cancel()
        database.close()
        api.close()
    }

    /** Calls to [endpoint] get no answer until [close], so the app runs into its read timeout. */
    fun neverAnswer(endpoint: Endpoint) = api.onCall(endpoint) { unanswered.await() }

    /** A route list and the products of [ROUTE], stored by refreshing them. */
    suspend fun givenStored(
        route: Route = testRoute(ROUTE),
        products: List<Product> = listOf(testProduct(1001), testProduct(1002)),
    ) {
        api.setRoutes(listOf(route))
        routes.refreshRoutes()
        api.setProducts(route.number, products)
        picking.refreshProducts(route.number)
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

    fun releaseWorker(): ReleaseLockWorker =
        TestListenableWorkerBuilder<ReleaseLockWorker>(
            context = ApplicationProvider.getApplicationContext<Context>(),
            inputData = ReleaseLockWorker.input(WORK_DAY, ROUTE),
        ).setWorkerFactory(
            object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ): ListenableWorker = ReleaseLockWorker(appContext, workerParameters, remote.picks, cached)
            },
        ).build()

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
                    SubmitPicksWorker(appContext, workerParameters, database, remote.picks, cached) { events += it }
            },
        ).build()
}
