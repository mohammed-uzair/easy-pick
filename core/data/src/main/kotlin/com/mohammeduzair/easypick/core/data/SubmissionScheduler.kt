package com.mohammeduzair.easypick.core.data

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration

/** Keeps WorkManager out of the repositories, so their tests only check what was asked for. */
internal interface SubmissionScheduler {
    fun schedule(routeNumber: Int)

    fun cancel(routeNumber: Int)

    /** Whether work for the route is still waiting or running. */
    suspend fun isScheduled(routeNumber: Int): Boolean

    /** Frees the lock of a route as soon as there is a connection. */
    fun scheduleRelease(
        day: WorkDay,
        routeNumber: Int,
    )

    fun cancelRelease(
        day: WorkDay,
        routeNumber: Int,
    )

    suspend fun isReleaseScheduled(
        day: WorkDay,
        routeNumber: Int,
    ): Boolean
}

private val FIRST_BACKOFF = 30.seconds

private fun workName(routeNumber: Int) = "submit-picks-$routeNumber"

/** Each work day has its own locks, under the same route numbers. */
private fun releaseName(
    day: WorkDay,
    routeNumber: Int,
) = "release-lock-${day.depotCode}-${day.date}-$routeNumber"

internal class WorkManagerSubmissionScheduler
    @Inject
    constructor(
        private val workManager: WorkManager,
    ) : SubmissionScheduler {
        override fun schedule(routeNumber: Int) {
            enqueue<SubmitPicksWorker>(
                workName(routeNumber),
                workDataOf(SubmitPicksWorker.KEY_ROUTE_NUMBER to routeNumber),
            )
        }

        override fun cancel(routeNumber: Int) {
            workManager.cancelUniqueWork(workName(routeNumber))
        }

        override suspend fun isScheduled(routeNumber: Int): Boolean = isWaiting(workName(routeNumber))

        override fun scheduleRelease(
            day: WorkDay,
            routeNumber: Int,
        ) {
            enqueue<ReleaseLockWorker>(releaseName(day, routeNumber), ReleaseLockWorker.input(day, routeNumber))
        }

        override fun cancelRelease(
            day: WorkDay,
            routeNumber: Int,
        ) {
            workManager.cancelUniqueWork(releaseName(day, routeNumber))
        }

        override suspend fun isReleaseScheduled(
            day: WorkDay,
            routeNumber: Int,
        ): Boolean = isWaiting(releaseName(day, routeNumber))

        private inline fun <reified T : ListenableWorker> enqueue(
            name: String,
            input: Data,
        ) {
            val request =
                OneTimeWorkRequestBuilder<T>()
                    .setInputData(input)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, FIRST_BACKOFF.toJavaDuration())
                    .build()
            workManager.enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, request)
        }

        private suspend fun isWaiting(name: String): Boolean =
            workManager.getWorkInfosForUniqueWorkFlow(name).first().any { !it.state.isFinished }
    }
