package com.mohammeduzair.easypick.core.data

import androidx.room3.withWriteTransaction
import com.mohammeduzair.easypick.core.database.EasyPickDatabase
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.RouteRepository
import com.mohammeduzair.easypick.core.domain.map
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.network.PickRemoteDataSource
import com.mohammeduzair.easypick.core.network.RouteRemoteDataSource
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** The database is the only thing read. The network only writes into it. */
internal class OfflineFirstRouteRepository
    @Inject
    constructor(
        private val database: EasyPickDatabase,
        private val remoteRoutes: RouteRemoteDataSource,
        private val remotePicks: PickRemoteDataSource,
        settings: CachedSettings,
        private val scheduler: SubmissionScheduler,
        private val guard: WorkDayGuard,
    ) : RouteRepository {
        override val routes: Flow<List<Route>> =
            combine(
                database.routeDao().observeAll(),
                settings.stored
                    .filterNotNull()
                    .map { it.routeGroup }
                    .distinctUntilChanged(),
            ) { rows, group ->
                rows.filter { group == null || group in it.groups }.map { it.toModel() }
            }

        override fun route(number: Int): Flow<Route?> = database.routeDao().observe(number).map { it?.toModel() }

        override suspend fun refreshRoutes(): Outcome<Unit> {
            val day = guard.current()
            guard.writeFor(day) { database.workDao().deleteOtherWorkDays(day.depotCode, day.date) }
            // All groups are asked for: the group is filtered when reading, so no route's products are dropped.
            return remoteRoutes.routes(day.depotCode, day.date, group = null).map { routes ->
                guard.writeFor(day) { database.routeDao().replaceAll(routes.map { it.toEntity() }) }
            }
        }

        override suspend fun refreshStatuses(): Outcome<Unit> {
            val day = guard.current()
            return remoteRoutes.statuses(day.depotCode, day.date).map { states ->
                guard.writeFor(day) {
                    database.withWriteTransaction {
                        states
                            .filter { database.pendingSubmissionDao().find(it.number) == null }
                            .forEach { database.routeDao().updateStatus(it.number, it.status, it.lock) }
                    }
                }
            }
        }

        override suspend fun claim(number: Int): Outcome<Unit> {
            val day = guard.current()
            // A release that runs after or beside the lock request would free the route again.
            return guard.routeLocks.withLock {
                val wasReleasing = scheduler.isReleaseScheduled(day, number)
                scheduler.cancelRelease(day, number)
                var isClaimed = false
                try {
                    lock(number, day).also { isClaimed = it is Outcome.Success }
                } finally {
                    if (wasReleasing && !isClaimed) scheduler.scheduleRelease(day, number)
                }
            }
        }

        private suspend fun lock(
            number: Int,
            day: WorkDay,
        ): Outcome<Unit> =
            when (val outcome = remotePicks.lock(day.depotCode, day.date, number)) {
                is Outcome.Success -> {
                    claimed(number, day)
                }

                is Outcome.Failure -> {
                    when {
                        outcome.error.isNoConnection() && canPickOffline(number) -> {
                            claimed(number, day)
                        }

                        outcome.error.isConflict() -> {
                            refreshStatuses()
                            outcome
                        }

                        else -> {
                            outcome
                        }
                    }
                }
            }

        override suspend fun discard(number: Int): Outcome<Unit> {
            val day = guard.current()
            // Stopping halfway would leave a submission waiting with nothing to send it, or a route locked.
            return withContext(NonCancellable) {
                // Held until the release is cancelled, so that its work can't send a second request meanwhile.
                guard.routeLocks.withLock {
                    scheduler.cancel(number)
                    database.workDao().discard(number)
                    // Scheduled before the request, so that the release is not lost with the process.
                    scheduler.scheduleRelease(day, number)
                    val outcome = remotePicks.unlock(day.depotCode, day.date, number)
                    if (!outcome.isWorthRetrying()) scheduler.cancelRelease(day, number)
                    outcome
                }
            }
        }

        private suspend fun claimed(
            number: Int,
            day: WorkDay,
        ): Outcome<Unit> =
            guard.writeFor(day) {
                database.workDao().claim(number, day.depotCode, day.date)
                Outcome.Success(Unit)
            } ?: Outcome.Failure(AppError.Api(ApiErrorCode.ROUTE_NOT_FOUND))

        private suspend fun canPickOffline(number: Int): Boolean =
            database.routeDao().find(number)?.lock == RouteLock.HELD_BY_ME && database.productDao().count(number) > 0
    }

private fun AppError.isNoConnection() = this == AppError.Offline || this == AppError.Timeout

/** The refusals of a lock that mean the shown statuses are out of date. */
private fun AppError.isConflict() =
    this is AppError.Api && (code == ApiErrorCode.ROUTE_LOCKED || code == ApiErrorCode.ROUTE_ALREADY_SERVED)
