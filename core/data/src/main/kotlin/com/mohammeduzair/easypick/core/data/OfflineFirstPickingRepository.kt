package com.mohammeduzair.easypick.core.data

import androidx.room3.withWriteTransaction
import com.mohammeduzair.easypick.core.database.EasyPickDatabase
import com.mohammeduzair.easypick.core.database.PendingSubmissionEntity
import com.mohammeduzair.easypick.core.database.PickEntity
import com.mohammeduzair.easypick.core.database.SubmittedPickEntity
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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.time.Clock

internal class OfflineFirstPickingRepository
    @Inject
    constructor(
        private val database: EasyPickDatabase,
        private val remote: PickRemoteDataSource,
        private val routes: RouteRepository,
        private val guard: WorkDayGuard,
        private val scheduler: SubmissionScheduler,
        private val clock: Clock,
    ) : PickingRepository {
        override fun products(routeNumber: Int): Flow<List<Product>> =
            database.productDao().observeWithPicks(routeNumber).map { rows -> rows.map { it.toModel() } }

        override val pendingSubmissions: Flow<List<PendingSubmission>> =
            database.pendingSubmissionDao().observeAll().map { rows -> rows.map { it.toModel() } }

        override suspend fun refreshProducts(routeNumber: Int): Outcome<Unit> {
            val day = guard.current()
            // An answer can be older than a submission that finishes while it is on its way.
            val before = database.withWriteTransaction { localPicks(routeNumber) }
            return when (val outcome = remote.products(day.depotCode, day.date, routeNumber)) {
                is Outcome.Success -> store(routeNumber, outcome.value, day, before)
                is Outcome.Failure -> outcome
            }
        }

        override suspend fun savePick(
            routeNumber: Int,
            productNumber: Int,
            quantity: Quantity,
        ) {
            // A stored negative amount would make every later read of the route fail.
            require(quantity.crates >= 0 && quantity.pieces >= 0) { "Negative quantity: $quantity" }
            guard.writeFor(guard.current()) {
                database.pickDao().upsert(
                    PickEntity(routeNumber, productNumber, quantity.crates, quantity.pieces, clock.now()),
                )
            }
        }

        override suspend fun submit(routeNumber: Int): Outcome<Unit> {
            val day = guard.current()
            if (database.picksToSend(routeNumber).values.none { it.crates > 0 || it.pieces > 0 }) {
                return Outcome.Failure(AppError.Api(ApiErrorCode.NOTHING_PICKED))
            }
            val previous = database.pendingSubmissionDao().find(routeNumber)
            if (previous?.errorCode == ApiErrorCode.LOCK_REQUIRED.name) {
                val claim = routes.claim(routeNumber)
                if (claim is Outcome.Failure) return claim
            }
            // Stopping halfway would leave a submission waiting with nothing to send it.
            val stored =
                withContext(NonCancellable) {
                    guard.writeFor(day) {
                        database.pendingSubmissionDao().upsert(
                            PendingSubmissionEntity(
                                routeNumber = routeNumber,
                                depotCode = day.depotCode,
                                salesDate = day.date,
                                createdAt = clock.now(),
                                state = SubmissionState.PENDING,
                                errorCode = null,
                            ),
                        )
                        scheduler.schedule(routeNumber)
                        Outcome.Success(Unit)
                    }
                }
            return stored ?: Outcome.Failure(AppError.Api(ApiErrorCode.ROUTE_NOT_FOUND))
        }

        /** The products and what the server says was picked arrive together or not at all. */
        private suspend fun store(
            routeNumber: Int,
            products: List<Product>,
            day: WorkDay,
            before: LocalPicks,
        ): Outcome<Unit> =
            guard.writeFor(day) { write(routeNumber, products, day, before) }
                ?: Outcome.Failure(AppError.Api(ApiErrorCode.ROUTE_NOT_FOUND))

        private suspend fun write(
            routeNumber: Int,
            products: List<Product>,
            day: WorkDay,
            before: LocalPicks,
        ): Outcome<Unit> =
            database.withWriteTransaction {
                // The route may have gone since the request: products can't be stored without it.
                if (database.routeDao().find(routeNumber) == null) {
                    Outcome.Failure(AppError.Api(ApiErrorCode.ROUTE_NOT_FOUND))
                } else {
                    database.productDao().replaceForRoute(routeNumber, products.map { it.toEntity(routeNumber) })
                    storeSent(
                        routeNumber,
                        products.mapNotNull { it.pick?.quantity?.toSubmittedPick(routeNumber, it.number, day) },
                        before,
                    )
                    Outcome.Success(Unit)
                }
            }

        /**
         * Others pick the route too, so the server's amounts count. Not when this device had some still to send
         * before or after the request, or sent some in between.
         */
        private suspend fun storeSent(
            routeNumber: Int,
            reported: List<SubmittedPickEntity>,
            before: LocalPicks,
        ) {
            val dao = database.submittedPickDao()
            val now = localPicks(routeNumber)
            if (before.hasUnsent || now.hasUnsent || before.sent != now.sent) {
                dao.insertIfAbsent(reported)
            } else {
                dao.clearRoute(routeNumber)
                dao.upsertAll(reported)
            }
        }

        private suspend fun localPicks(routeNumber: Int) =
            LocalPicks(
                hasUnsent =
                    database.pendingSubmissionDao().find(routeNumber) != null ||
                        database.pickDao().forRoute(routeNumber).isNotEmpty(),
                sent = database.submittedPickDao().forRoute(routeNumber),
            )

        /** What this device holds for a route besides the server's products. */
        private data class LocalPicks(
            val hasUnsent: Boolean,
            val sent: List<SubmittedPickEntity>,
        )
    }
