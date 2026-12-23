package com.mohammeduzair.easypick.core.data

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.time.Duration
import javax.inject.Inject

/** Keeps WorkManager out of the repository, so its tests only check what was asked for. */
internal interface SelectionScheduler {
    fun schedule(depotCode: String)
}

private val FIRST_BACKOFF: Duration = Duration.ofSeconds(30)

internal class WorkManagerSelectionScheduler
    @Inject
    constructor(
        private val workManager: WorkManager,
    ) : SelectionScheduler {
        override fun schedule(depotCode: String) {
            val request =
                OneTimeWorkRequestBuilder<SelectDepotWorker>()
                    .setInputData(workDataOf(SelectDepotWorker.KEY_DEPOT_CODE to depotCode))
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, FIRST_BACKOFF)
                    .build()
            workManager.enqueueUniqueWork("select-depot-$depotCode", ExistingWorkPolicy.REPLACE, request)
        }
    }
