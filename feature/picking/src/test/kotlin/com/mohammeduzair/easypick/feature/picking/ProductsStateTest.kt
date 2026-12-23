package com.mohammeduzair.easypick.feature.picking

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.PendingSubmission
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.SortField
import com.mohammeduzair.easypick.core.testing.testPendingSubmission
import com.mohammeduzair.easypick.core.testing.testPick
import com.mohammeduzair.easypick.core.testing.testProduct
import com.mohammeduzair.easypick.core.testing.testRoute
import org.junit.Test

class ProductsStateTest {
    private val milk = testProduct(number = 1, name = "Milk", pick = testPick())
    private val bread =
        testProduct(number = 2, name = "Bread", pick = testPick(status = PickStatus.PARTIALLY_PICKED))
    private val rolls = testProduct(number = 3, name = "Rolls")
    private val products = listOf(milk, bread, rolls)

    private fun state(
        input: ProductsInput = ProductsInput(),
        pending: List<PendingSubmission> = emptyList(),
    ) = productsState(140, testRoute(number = 140, name = "North"), products, pending, input)

    @Test
    fun `the counts are about the whole route, not the shown list`() {
        val state = state(ProductsInput(query = "Bread"))

        assertThat(state.products.map { it.number }).containsExactly(2)
        assertThat(state.pickedCount).isEqualTo(1)
        assertThat(state.totalCount).isEqualTo(3)
    }

    @Test
    fun `filtering and searching keep the picks`() {
        val state = state(ProductsInput(query = "Milk"))

        assertThat(state.products.single().status).isEqualTo(PickStatus.PICKED)
    }

    @Test
    fun `choosing only a sort order keeps all products`() {
        val state = state(ProductsInput(filter = ListFilter(sortField = SortField.Description)))

        assertThat(state.products.map { it.number }).containsExactly(2, 1, 3).inOrder()
    }

    @Test
    fun `no products and no answer yet is loading with an empty list`() {
        val state = productsState(140, null, emptyList(), emptyList(), ProductsInput(isRefreshing = true))

        assertThat(state.isLoading).isTrue()
        assertThat(state.products).isEmpty()
    }

    @Test
    fun `a failed submission carries its reason and only of this route`() {
        val pending =
            listOf(
                testPendingSubmission(140, SubmissionState.FAILED, ApiErrorCode.LOCK_REQUIRED),
                testPendingSubmission(routeNumber = 141),
            )

        val state = state(pending = pending)

        assertThat(state.submission).isEqualTo(SubmissionState.FAILED)
        assertThat(state.submissionError).isEqualTo(AppError.Api(ApiErrorCode.LOCK_REQUIRED))
        assertThat(state.needsLeaveConfirmation).isTrue()
    }

    @Test
    fun `picks that wait to sync need no question on leaving`() {
        val state = state(pending = listOf(testPendingSubmission(routeNumber = 140)))

        assertThat(state.needsLeaveConfirmation).isFalse()
    }

    @Test
    fun `sent picks need no question on leaving`() {
        val sent = listOf(testProduct(pick = testPick(sent = true)))

        val state = productsState(140, null, sent, emptyList(), ProductsInput())

        assertThat(state.needsLeaveConfirmation).isFalse()
    }
}
