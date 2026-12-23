package com.mohammeduzair.easypick.core.data

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.mohammeduzair.easypick.core.database.DepotSelectionDao
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.SelectionState
import com.mohammeduzair.easypick.core.network.DepotRemoteDataSource
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Sends one saved selection to the server. */
@HiltWorker
internal class SelectDepotWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val selections: DepotSelectionDao,
        private val remote: DepotRemoteDataSource,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val code = inputData.getString(KEY_DEPOT_CODE) ?: return Result.failure()
            if (selections.find(code) == null) return Result.success() // nothing left to send

            return when (val outcome = remote.select(code)) {
                is Outcome.Success -> {
                    selections.updateState(code, SelectionState.SELECTED)
                    Result.success()
                }

                is Outcome.Failure -> {
                    when (val error = outcome.error) {
                        AppError.Offline, AppError.Timeout, AppError.ServerFailure -> Result.retry()
                        is AppError.Api -> fail(code, error.code.name)
                        is AppError.Unexpected -> fail(code, errorCode = null)
                    }
                }
            }
        }

        /** Keeps what the user chose, so the screen can offer to try again. */
        private suspend fun fail(
            code: String,
            errorCode: String?,
        ): Result {
            selections.updateState(code, SelectionState.FAILED, errorCode)
            return Result.failure()
        }

        companion object {
            const val KEY_DEPOT_CODE = "depotCode"
        }
    }
