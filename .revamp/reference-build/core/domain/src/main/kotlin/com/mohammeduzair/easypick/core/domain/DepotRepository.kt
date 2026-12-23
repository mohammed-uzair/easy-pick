package com.mohammeduzair.easypick.core.domain

import com.mohammeduzair.easypick.core.model.Depot
import kotlinx.coroutines.flow.Flow

interface DepotRepository {
    val depots: Flow<List<Depot>>

    suspend fun refresh(): Outcome<Unit>

    /** Saved on the device at once and sent later, so it also works offline. */
    suspend fun select(code: String): Outcome<Unit>
}
