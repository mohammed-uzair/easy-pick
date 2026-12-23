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
