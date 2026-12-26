package com.mohammeduzair.easypick.core.data

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.network.PickRemoteDataSource
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate

/** Frees the lock of a route whose picks were dropped while the server could not be reached. */
@HiltWorker
internal class ReleaseLockWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val remote: PickRemoteDataSource,
        private val guard: WorkDayGuard,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val depotCode = checkNotNull(inputData.getString(KEY_DEPOT_CODE))
            val salesDate = LocalDate.parse(checkNotNull(inputData.getString(KEY_SALES_DATE)))
            val routeNumber = inputData.getInt(KEY_ROUTE_NUMBER, 0)
            val outcome = guard.routeLocks.withLock { remote.unlock(depotCode, salesDate, routeNumber) }
            return when {
                outcome is Outcome.Success -> Result.success()

                outcome.isWorthRetrying() -> Result.retry()

                // Refused: the lock is no longer this device's to free.
                else -> Result.failure()
            }
        }

        companion object {
            private const val KEY_DEPOT_CODE = "depotCode"
            private const val KEY_SALES_DATE = "salesDate"
            private const val KEY_ROUTE_NUMBER = "routeNumber"

            fun input(
                day: WorkDay,
                routeNumber: Int,
            ): Data =
                workDataOf(
                    KEY_DEPOT_CODE to day.depotCode,
                    KEY_SALES_DATE to day.date.toString(),
                    KEY_ROUTE_NUMBER to routeNumber,
                )
        }
    }
