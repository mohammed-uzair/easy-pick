package com.mohammeduzair.easypick.core.data

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.room3.withWriteTransaction
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.mohammeduzair.easypick.core.analytics.AnalyticsEvent
import com.mohammeduzair.easypick.core.analytics.AnalyticsTracker
import com.mohammeduzair.easypick.core.database.EasyPickDatabase
import com.mohammeduzair.easypick.core.database.PendingSubmissionEntity
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.network.PickRemoteDataSource
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Sends the picks of one submitted route to the server. */
@HiltWorker
internal class SubmitPicksWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val database: EasyPickDatabase,
        private val remote: PickRemoteDataSource,
        private val settings: CachedSettings,
        private val tracker: AnalyticsTracker,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            settings.current()
            val routeNumber = inputData.getInt(KEY_ROUTE_NUMBER, 0)
            // Without a row the submission was discarded, so there is nothing left to send.
            val submission = database.pendingSubmissionDao().find(routeNumber) ?: return Result.success()
            val picks = database.picksToSend(routeNumber)

            return when (
                val outcome = remote.submit(submission.depotCode, submission.salesDate, routeNumber, picks)
            ) {
                is Outcome.Success -> {
                    complete(submission, outcome.value, picks)
                }

                is Outcome.Failure -> {
                    when (val error = outcome.error) {
                        AppError.Offline, AppError.Timeout, AppError.ServerFailure -> Result.retry()
                        is AppError.Api -> fail(submission, error.code.name)
                        is AppError.Unexpected -> fail(submission, errorCode = null)
                    }
                }
            }
        }

        private suspend fun complete(
            submission: PendingSubmissionEntity,
            status: RouteStatus,
            picks: Map<Int, Quantity>,
        ): Result {
            val day = WorkDay(submission.depotCode, submission.salesDate)
            val sent =
                picks.map { (product, quantity) -> quantity.toSubmittedPick(submission.routeNumber, product, day) }
            val completed =
                database.withWriteTransaction {
                    // Cancelling can come too late: after a discard or a new work day nothing may be written.
                    val isPending = database.pendingSubmissionDao().find(submission.routeNumber) != null
                    if (isPending) database.workDao().completeSubmission(submission, status, sent)
                    isPending
                }
            if (completed) tracker.track(AnalyticsEvent.RouteSubmitted(submission.routeNumber, status))
            return Result.success()
        }

        /** Keeps the picks, so the screen can offer to try again. */
        private suspend fun fail(
            submission: PendingSubmissionEntity,
            errorCode: String?,
        ): Result {
            database.withWriteTransaction {
                val pending = database.pendingSubmissionDao()
                // A newer submission of the route is not the one that was refused.
                if (pending.find(submission.routeNumber)?.createdAt == submission.createdAt) {
                    pending.updateState(submission.routeNumber, SubmissionState.FAILED, errorCode)
                }
            }
            return Result.failure()
        }

        companion object {
            const val KEY_ROUTE_NUMBER = "routeNumber"
        }
    }
