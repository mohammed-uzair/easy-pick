package com.mohammeduzair.easypick.core.testing

import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.PendingSubmission
import com.mohammeduzair.easypick.core.domain.PickingRepository
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Quantity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

data class SavedPick(
    val routeNumber: Int,
    val productNumber: Int,
    val quantity: Quantity,
)

/**
 * In-memory [PickingRepository]. Set an `on...` lambda to fail a call, or to suspend it until the test
 * lets it answer. A call changes no data: use [emit] and [emitPending] for that.
 */
class FakePickingRepository(
    initialProducts: Map<Int, List<Product>> = emptyMap(),
    initialPending: List<PendingSubmission> = emptyList(),
) : PickingRepository {
    private val storedProducts = MutableStateFlow(initialProducts)
    private val storedPending = MutableStateFlow(initialPending)

    override val pendingSubmissions: Flow<List<PendingSubmission>> = storedPending

    var onRefreshProducts: suspend (routeNumber: Int) -> Outcome<Unit> = { Outcome.Success(Unit) }
    var onSavePick: suspend (SavedPick) -> Unit = {}
    var onSubmit: suspend (routeNumber: Int) -> Outcome<Unit> = { Outcome.Success(Unit) }

    private val refreshed = mutableListOf<Int>()
    val refreshedRoutes: List<Int> get() = refreshed

    private val saved = mutableListOf<SavedPick>()
    val savedPicks: List<SavedPick> get() = saved

    private val submitted = mutableListOf<Int>()
    val submittedRoutes: List<Int> get() = submitted

    fun emit(
        routeNumber: Int,
        products: List<Product>,
    ) {
        storedProducts.update { it + (routeNumber to products) }
    }

    fun emitPending(submissions: List<PendingSubmission>) {
        storedPending.value = submissions
    }

    override fun products(routeNumber: Int): Flow<List<Product>> =
        storedProducts.map { it[routeNumber].orEmpty() }.distinctUntilChanged()

    override suspend fun refreshProducts(routeNumber: Int): Outcome<Unit> {
        refreshed += routeNumber
        return onRefreshProducts(routeNumber)
    }

    override suspend fun savePick(
        routeNumber: Int,
        productNumber: Int,
        quantity: Quantity,
    ) {
        val pick = SavedPick(routeNumber, productNumber, quantity)
        saved += pick
        onSavePick(pick)
    }

    override suspend fun submit(routeNumber: Int): Outcome<Unit> {
        submitted += routeNumber
        return onSubmit(routeNumber)
    }
}
