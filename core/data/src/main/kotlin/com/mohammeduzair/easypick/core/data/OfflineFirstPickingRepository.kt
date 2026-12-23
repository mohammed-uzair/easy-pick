package com.mohammeduzair.easypick.core.data

import androidx.room3.withWriteTransaction
import com.mohammeduzair.easypick.core.database.EasyPickDatabase
import com.mohammeduzair.easypick.core.database.PendingSubmissionEntity
import com.mohammeduzair.easypick.core.database.PickEntity
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.PendingSubmission
import com.mohammeduzair.easypick.core.domain.PickingRepository
import com.mohammeduzair.easypick.core.domain.RouteRepository
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.network.PickRemoteDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject

internal class OfflineFirstPickingRepository
    @Inject
    constructor(
        private val database: EasyPickDatabase,
        private val remote: PickRemoteDataSource,
        private val routes: RouteRepository,
        private val settings: CachedSettings,
        private val scheduler: SubmissionScheduler,
        private val clock: Clock,
    ) : PickingRepository {
        override fun products(routeNumber: Int): Flow<List<Product>> =
            database.productDao().observeWithPicks(routeNumber).map { rows -> rows.map { it.toModel() } }

        override val pendingSubmissions: Flow<List<PendingSubmission>> =
            database.pendingSubmissionDao().observeAll().map { rows -> rows.map { it.toModel() } }

        override suspend fun refreshProducts(routeNumber: Int): Outcome<Unit> {
            val day = settings.workDay(clock)
            return when (val outcome = remote.products(day.depotCode, day.date, routeNumber)) {
                is Outcome.Success -> store(routeNumber, outcome.value, day)
                is Outcome.Failure -> outcome
            }
        }

        override suspend fun savePick(
            routeNumber: Int,
            productNumber: Int,
            quantity: Quantity,
        ) {
            database.pickDao().upsert(
                PickEntity(routeNumber, productNumber, quantity.crates, quantity.pieces, clock.instant()),
            )
        }

        override suspend fun submit(routeNumber: Int): Outcome<Unit> {
            val day = settings.workDay(clock)
            if (database.picksToSend(routeNumber).values.none { it.crates > 0 || it.pieces > 0 }) {
                return Outcome.Failure(AppError.Api(ApiErrorCode.NOTHING_PICKED))
            }
            val previous = database.pendingSubmissionDao().find(routeNumber)
            if (previous?.errorCode == ApiErrorCode.LOCK_REQUIRED.name) {
                val claim = routes.claim(routeNumber)
                if (claim is Outcome.Failure) return claim
            }
            database.pendingSubmissionDao().upsert(
                PendingSubmissionEntity(
                    routeNumber = routeNumber,
                    depotCode = day.depotCode,
                    salesDate = day.date,
                    createdAt = clock.instant(),
                    state = SubmissionState.PENDING,
                    errorCode = null,
                ),
            )
            scheduler.schedule(routeNumber)
            return Outcome.Success(Unit)
        }

        /** The products and what the server says was picked arrive together or not at all. */
        private suspend fun store(
            routeNumber: Int,
            products: List<Product>,
            day: WorkDay,
        ): Outcome<Unit> =
            database.withWriteTransaction {
                // The route may have gone since the request: products can't be stored without it.
                if (database.routeDao().find(routeNumber) == null) {
                    Outcome.Failure(AppError.Api(ApiErrorCode.ROUTE_NOT_FOUND))
                } else {
                    database.productDao().replaceForRoute(routeNumber, products.map { it.toEntity(routeNumber) })
                    database.submittedPickDao().insertIfAbsent(
                        products.mapNotNull { it.pick?.quantity?.toSubmittedPick(routeNumber, it.number, day) },
                    )
                    Outcome.Success(Unit)
                }
            }
    }
