package com.mohammeduzair.easypick.core.data

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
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
}

private val FIRST_BACKOFF = 30.seconds

private fun workName(routeNumber: Int) = "submit-picks-$routeNumber"

internal class WorkManagerSubmissionScheduler
    @Inject
    constructor(
        private val workManager: WorkManager,
    ) : SubmissionScheduler {
        override fun schedule(routeNumber: Int) {
            val request =
                OneTimeWorkRequestBuilder<SubmitPicksWorker>()
                    .setInputData(workDataOf(SubmitPicksWorker.KEY_ROUTE_NUMBER to routeNumber))
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, FIRST_BACKOFF.toJavaDuration())
                    .build()
            workManager.enqueueUniqueWork(workName(routeNumber), ExistingWorkPolicy.REPLACE, request)
        }

        override fun cancel(routeNumber: Int) {
            workManager.cancelUniqueWork(workName(routeNumber))
        }

        override suspend fun isScheduled(routeNumber: Int): Boolean =
            workManager.getWorkInfosForUniqueWorkFlow(workName(routeNumber)).first().any { !it.state.isFinished }
    }
