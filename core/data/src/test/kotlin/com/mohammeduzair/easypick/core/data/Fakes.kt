package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.datastore.SettingsDataSource
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.pickStatus
import com.mohammeduzair.easypick.core.domain.routeStatusAfterSubmit
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.PapersSaved
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.model.ThemeSetting
import com.mohammeduzair.easypick.core.network.PickRemoteDataSource
import com.mohammeduzair.easypick.core.network.RouteRemoteDataSource
import com.mohammeduzair.easypick.core.network.RouteState
import com.mohammeduzair.easypick.core.network.StatisticsRemoteDataSource
import com.mohammeduzair.easypick.core.testing.testRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import java.time.LocalDate

internal class FakeSettingsDataSource(
    initial: AppSettings? = AppSettings(),
) : SettingsDataSource {
    private val stored = MutableStateFlow(initial)

    override val settings = stored.filterNotNull()

    fun emit(settings: AppSettings) {
        stored.value = settings
    }

    var onSetWorkDay: suspend () -> Unit = {}

    private fun change(transform: (AppSettings) -> AppSettings) = stored.update { it?.let(transform) }

    override suspend fun setWorkDay(
        depotCode: String,
        salesDate: LocalDate?,
    ) {
        onSetWorkDay()
        change { it.copy(depotCode = depotCode, salesDate = salesDate) }
    }

    override suspend fun setRouteGroup(group: ProductGroup?) = change { it.copy(routeGroup = group) }

    override suspend fun setTheme(theme: ThemeSetting) = change { it.copy(theme = theme) }

    override suspend fun setSoundsEnabled(enabled: Boolean) = change { it.copy(soundsEnabled = enabled) }

    override suspend fun setOnboardingCompleted(completed: Boolean) =
        change { it.copy(onboardingCompleted = completed) }

    override suspend fun setAnalyticsConsent(granted: Boolean) = change { it.copy(analyticsConsent = granted) }

    override suspend fun setRouteFilter(filter: ListFilter) = change { it.copy(routeFilter = filter) }

    override suspend fun setProductFilter(filter: ListFilter) = change { it.copy(productFilter = filter) }
}

/** One request as the server got it. */
internal data class Call(
    val name: String,
    val depotCode: String,
    val date: LocalDate,
    val routeNumber: Int? = null,
)

internal class FakePickRemote(
    private val calls: MutableList<Call>,
) : PickRemoteDataSource {
    var lockResult: Outcome<Unit> = Outcome.Success(Unit)
    var unlockResult: Outcome<Unit> = Outcome.Success(Unit)
    var productsResult: Outcome<List<Product>> = Outcome.Success(emptyList())

    /** Null answers as the server would for the sent picks. */
    var submitResult: Outcome<RouteStatus>? = null
    var onSubmit: suspend () -> Unit = {}
    var onLock: suspend () -> Unit = {}
    var onProducts: suspend () -> Unit = {}
    var onUnlock: suspend () -> Unit = {}
    val submitted = mutableListOf<Map<Int, Quantity>>()

    override suspend fun lock(
        depotCode: String,
        date: LocalDate,
        routeNumber: Int,
    ): Outcome<Route> {
        calls += Call("lock", depotCode, date, routeNumber)
        onLock()
        return when (val result = lockResult) {
            is Outcome.Success -> Outcome.Success(testRoute(routeNumber))
            is Outcome.Failure -> result
        }
    }

    override suspend fun unlock(
        depotCode: String,
        date: LocalDate,
        routeNumber: Int,
    ): Outcome<Unit> {
        calls += Call("unlock", depotCode, date, routeNumber)
        onUnlock()
        return unlockResult
    }

    override suspend fun products(
        depotCode: String,
        date: LocalDate,
        routeNumber: Int,
    ): Outcome<List<Product>> {
        calls += Call("products", depotCode, date, routeNumber)
        // What the server answers is fixed when the request arrives, not when the answer does.
        val answer = productsResult
        onProducts()
        return answer
    }

    override suspend fun submit(
        depotCode: String,
        date: LocalDate,
        routeNumber: Int,
        picks: Map<Int, Quantity>,
    ): Outcome<RouteStatus> {
        calls += Call("submit", depotCode, date, routeNumber)
        submitted += picks
        onSubmit()
        return submitResult ?: Outcome.Success(statusOf(picks))
    }

    private fun statusOf(picks: Map<Int, Quantity>): RouteStatus {
        val products = (productsResult as Outcome.Success).value
        val statuses =
            products.map {
                pickStatus(picks[it.number] ?: Quantity(0, 0), it.freshLoad, it.unitsPerCrate)
            }
        return checkNotNull(routeStatusAfterSubmit(statuses))
    }
}

internal class FakeRouteRemote(
    private val calls: MutableList<Call>,
) : RouteRemoteDataSource {
    var routesResult: Outcome<List<Route>> = Outcome.Success(emptyList())
    var statusesResult: Outcome<List<RouteState>> = Outcome.Success(emptyList())
    val askedGroups = mutableListOf<ProductGroup?>()
    var onRoutes: suspend () -> Unit = {}
    var onStatuses: suspend () -> Unit = {}

    override suspend fun routes(
        depotCode: String,
        date: LocalDate,
        group: ProductGroup?,
    ): Outcome<List<Route>> {
        calls += Call("routes", depotCode, date)
        askedGroups += group
        val answer = routesResult
        onRoutes()
        return answer
    }

    override suspend fun statuses(
        depotCode: String,
        date: LocalDate,
    ): Outcome<List<RouteState>> {
        calls += Call("statuses", depotCode, date)
        val answer = statusesResult
        onStatuses()
        return answer
    }

    override suspend fun route(
        depotCode: String,
        date: LocalDate,
        routeNumber: Int,
    ): Outcome<Route> = error("Not used by the repositories")
}

internal class FakeStatisticsRemote : StatisticsRemoteDataSource {
    var result: Outcome<PapersSaved> = Outcome.Success(PapersSaved(0, emptyList()))
    val asked = mutableListOf<Triple<String, LocalDate, LocalDate>>()

    override suspend fun papersSaved(
        depotCode: String,
        from: LocalDate,
        to: LocalDate,
    ): Outcome<PapersSaved> {
        asked += Triple(depotCode, from, to)
        return result
    }
}

internal class RecordingScheduler(
    private val calls: MutableList<Call>,
) : SubmissionScheduler {
    val scheduled = mutableListOf<Int>()
    val cancelled = mutableListOf<Int>()
    var onCancel: () -> Unit = {}

    /** Routes whose work is still waiting or running. */
    val working = mutableSetOf<Int>()

    override suspend fun isScheduled(routeNumber: Int) = routeNumber in working

    override fun schedule(routeNumber: Int) {
        scheduled += routeNumber
    }

    override fun cancel(routeNumber: Int) {
        cancelled += routeNumber
        calls += Call("cancel", "", LocalDate.MIN, routeNumber)
        onCancel()
    }
}
