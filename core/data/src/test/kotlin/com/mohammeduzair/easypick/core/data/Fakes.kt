package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.datastore.SettingsDataSource
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.ThemeSetting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate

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

internal class RecordingScheduler : SubmissionScheduler {
    val scheduled = mutableListOf<Int>()
    val cancelled = mutableListOf<Int>()
    var onCancel: () -> Unit = {}

    /** Routes whose work is still waiting or running. */
    val working = mutableSetOf<Int>()

    /** The locks that wait to be freed. */
    val releases = mutableSetOf<Pair<WorkDay, Int>>()

    override suspend fun isScheduled(routeNumber: Int) = routeNumber in working

    override fun scheduleRelease(
        day: WorkDay,
        routeNumber: Int,
    ) {
        releases += day to routeNumber
    }

    override fun cancelRelease(
        day: WorkDay,
        routeNumber: Int,
    ) {
        releases -= day to routeNumber
    }

    override suspend fun isReleaseScheduled(
        day: WorkDay,
        routeNumber: Int,
    ) = day to routeNumber in releases

    override fun schedule(routeNumber: Int) {
        scheduled += routeNumber
    }

    override fun cancel(routeNumber: Int) {
        cancelled += routeNumber
        onCancel()
    }
}
