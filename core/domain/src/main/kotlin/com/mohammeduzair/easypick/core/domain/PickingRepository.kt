package com.mohammeduzair.easypick.core.domain

import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Quantity
import kotlinx.coroutines.flow.Flow

interface PickingRepository {
    fun products(routeNumber: Int): Flow<List<Product>>

    val pendingSubmissions: Flow<List<PendingSubmission>>

    suspend fun refreshProducts(routeNumber: Int): Outcome<Unit>

    suspend fun savePick(
        routeNumber: Int,
        productNumber: Int,
        quantity: Quantity,
    )

    suspend fun submit(routeNumber: Int): Outcome<Unit>
}
