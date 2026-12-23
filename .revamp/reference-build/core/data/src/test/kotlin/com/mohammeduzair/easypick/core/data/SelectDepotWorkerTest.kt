package com.mohammeduzair.easypick.core.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.database.DepotSelectionEntity
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.SelectionState
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SelectDepotWorkerTest {
    private val database = inMemoryDatabase()
    private val selections = database.depotSelectionDao()
    private val remote = FakeDepotRemoteDataSource()

    @After
    fun close() = database.close()

    @Test
    fun `accepted selection is marked as selected`() =
        runTest {
            givenPending()

            assertThat(worker().doWork()).isEqualTo(Result.success())

            assertThat(remote.selected).containsExactly("101")
            assertThat(stored()).isEqualTo(DepotSelectionEntity("101", SelectionState.SELECTED))
        }

    @Test
    fun `server error is retried and the selection stays pending`() = assertRetried(AppError.ServerFailure)

    @Test
    fun `no connection is retried`() = assertRetried(AppError.Offline)

    @Test
    fun `timeout is retried`() = assertRetried(AppError.Timeout)

    @Test
    fun `refused selection is marked failed with its code`() =
        runTest {
            givenPending()
            remote.selectResult = Outcome.Failure(AppError.Api(ApiErrorCode.DEPOT_CLOSED))

            assertThat(worker().doWork()).isEqualTo(Result.failure())

            assertThat(stored()).isEqualTo(DepotSelectionEntity("101", SelectionState.FAILED, "DEPOT_CLOSED"))
        }

    @Test
    fun `selection that no longer exists is not sent`() =
        runTest {
            assertThat(worker().doWork()).isEqualTo(Result.success())

            assertThat(remote.selected).isEmpty()
        }

    private fun assertRetried(error: AppError) =
        runTest {
            givenPending()
            remote.selectResult = Outcome.Failure(error)

            assertThat(worker().doWork()).isEqualTo(Result.retry())

            assertThat(stored()).isEqualTo(DepotSelectionEntity("101", SelectionState.PENDING))
        }

    private suspend fun givenPending() = selections.upsert(DepotSelectionEntity("101", SelectionState.PENDING))

    private suspend fun stored() = selections.find("101")

    private fun worker(): SelectDepotWorker =
        TestListenableWorkerBuilder<SelectDepotWorker>(
            context = ApplicationProvider.getApplicationContext<Context>(),
            inputData = workDataOf(SelectDepotWorker.KEY_DEPOT_CODE to "101"),
        ).setWorkerFactory(
            object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ): ListenableWorker = SelectDepotWorker(appContext, workerParameters, selections, remote)
            },
        ).build()
}
