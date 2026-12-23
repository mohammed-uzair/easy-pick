# Repository and sync

## Contents
- Module build file
- Mapping and repository
- Scheduler
- Worker
- Hilt module
- Worker tests

## Module build file
`core/data/build.gradle.kts` already exists with its plugins and modules. Keep every one of them; never replace the file. This code needs these lines, so check they are there and add only what is missing:
```kotlin
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler) // generates the factory of @HiltWorker; hilt-compiler alone does not

    testImplementation(libs.androidx.work.testing)
```

## Mapping and repository
`core/data/src/main/kotlin/com/mohammeduzair/easypick/core/data/DepotMapping.kt`
```kotlin
package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.database.DepotEntity
import com.mohammeduzair.easypick.core.database.DepotWithSelection
import com.mohammeduzair.easypick.core.model.Depot
import com.mohammeduzair.easypick.core.model.SelectionState

internal fun Depot.toEntity() = DepotEntity(code = code, name = name)

internal fun DepotWithSelection.toModel() =
    Depot(code = depot.code, name = depot.name, selection = selectionState ?: SelectionState.NONE)
```

`core/data/src/main/kotlin/com/mohammeduzair/easypick/core/data/OfflineFirstDepotRepository.kt`
```kotlin
package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.database.DepotDao
import com.mohammeduzair.easypick.core.database.DepotSelectionDao
import com.mohammeduzair.easypick.core.database.DepotSelectionEntity
import com.mohammeduzair.easypick.core.database.DepotWithSelection
import com.mohammeduzair.easypick.core.domain.DepotRepository
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.map
import com.mohammeduzair.easypick.core.model.Depot
import com.mohammeduzair.easypick.core.model.SelectionState
import com.mohammeduzair.easypick.core.network.DepotRemoteDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** The database is the only thing read. The network only writes into it. */
internal class OfflineFirstDepotRepository
    @Inject
    constructor(
        private val depotDao: DepotDao,
        private val selectionDao: DepotSelectionDao,
        private val remote: DepotRemoteDataSource,
        private val scheduler: SelectionScheduler,
    ) : DepotRepository {
        override val depots: Flow<List<Depot>> =
            depotDao.observeAll().map { rows -> rows.map(DepotWithSelection::toModel) }

        override suspend fun refresh(): Outcome<Unit> =
            remote.depots().map { depots -> depotDao.replaceAll(depots.map(Depot::toEntity)) }

        override suspend fun select(code: String): Outcome<Unit> {
            selectionDao.upsert(DepotSelectionEntity(code, SelectionState.PENDING))
            scheduler.schedule(code)
            return Outcome.Success(Unit)
        }
    }
```

## Scheduler
Unique work per item with `REPLACE`: a new choice cancels the older attempt.

`core/data/src/main/kotlin/com/mohammeduzair/easypick/core/data/SelectionScheduler.kt`
```kotlin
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
```

## Worker
`core/data/src/main/kotlin/com/mohammeduzair/easypick/core/data/SelectDepotWorker.kt`
```kotlin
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
```

## Hilt module
`core/data/src/main/kotlin/com/mohammeduzair/easypick/core/data/di/DataModule.kt`
```kotlin
package com.mohammeduzair.easypick.core.data.di

import android.content.Context
import androidx.work.WorkManager
import com.mohammeduzair.easypick.core.data.OfflineFirstDepotRepository
import com.mohammeduzair.easypick.core.data.SelectionScheduler
import com.mohammeduzair.easypick.core.data.WorkManagerSelectionScheduler
import com.mohammeduzair.easypick.core.domain.DepotRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface DataModule {
    @Binds
    @Singleton
    fun depotRepository(repository: OfflineFirstDepotRepository): DepotRepository

    @Binds
    fun selectionScheduler(scheduler: WorkManagerSelectionScheduler): SelectionScheduler

    companion object {
        @Provides
        fun workManager(
            @ApplicationContext context: Context,
        ): WorkManager = WorkManager.getInstance(context)
    }
}
```

## Worker tests
`TestListenableWorkerBuilder` needs a `WorkerFactory` that passes the fakes into the constructor.

`core/data/src/test/kotlin/com/mohammeduzair/easypick/core/data/SelectDepotWorkerTest.kt` (excerpt)
```kotlin
@Test
fun `server error is retried and the selection stays pending`() = assertRetried(AppError.ServerFailure)

@Test
fun `no connection is retried`() = assertRetried(AppError.Offline)

@Test
fun `timeout is retried`() = assertRetried(AppError.Timeout)
```

`core/data/src/test/kotlin/com/mohammeduzair/easypick/core/data/SelectDepotWorkerTest.kt` (excerpt)
```kotlin
@Test
fun `refused selection is marked failed with its code`() =
    runTest {
        givenPending()
        remote.selectResult = Outcome.Failure(AppError.Api(ApiErrorCode.DEPOT_CLOSED))

        assertThat(worker().doWork()).isEqualTo(Result.failure())

        assertThat(stored()).isEqualTo(DepotSelectionEntity("101", SelectionState.FAILED, "DEPOT_CLOSED"))
    }
```

`core/data/src/test/kotlin/com/mohammeduzair/easypick/core/data/SelectDepotWorkerTest.kt` (excerpt)
```kotlin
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
```
