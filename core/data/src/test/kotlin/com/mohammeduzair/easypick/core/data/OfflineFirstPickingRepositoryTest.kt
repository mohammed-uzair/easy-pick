package com.mohammeduzair.easypick.core.data

import androidx.sqlite.SQLiteException
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.PendingSubmission
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.Pick
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.testing.testPick
import com.mohammeduzair.easypick.core.testing.testProduct
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineFirstPickingRepositoryTest {
    private val fixture = DataFixture()
    private val picking = fixture.picking

    private val bread = testProduct(1001)
    private val milk = testProduct(1002)

    @After
    fun close() = fixture.close()

    private suspend fun products() = picking.products(ROUTE).first()

    private suspend fun pending() = picking.pendingSubmissions.first()

    @Test
    fun `a saved pick shows at once without the server`() =
        runTest {
            fixture.givenStored()

            picking.products(ROUTE).test {
                assertThat(awaitItem().map { it.pick }).containsExactly(null, null)
                picking.savePick(ROUTE, 1001, Quantity(1, 0))
                assertThat(awaitItem().first().pick)
                    .isEqualTo(Pick(Quantity(1, 0), PickStatus.PARTIALLY_PICKED, sent = false))
            }
            assertThat(fixture.calls).isEmpty()
            assertThat(fixture.api.calls).isEmpty()
        }

    @Test
    fun `saving picks keeps a product's groups and names`() =
        runTest {
            val product =
                bread.copy(nameArabic = "خبز", groups = setOf(ProductGroup.BAKERY, ProductGroup.CUSTOMER))
            fixture.givenStored(products = listOf(product))

            picking.savePick(ROUTE, 1001, Quantity(2, 0))

            assertThat(products()).containsExactly(product.copy(pick = testPick()))
        }

    @Test
    fun `a negative quantity is refused and the route stays readable`() =
        runTest {
            fixture.givenStored()

            listOf(Quantity(-1, 0), Quantity(0, -1)).forEach {
                val failure =
                    try {
                        picking.savePick(ROUTE, 1001, it)
                        null
                    } catch (e: IllegalArgumentException) {
                        e
                    }
                assertThat(failure).isNotNull()
            }

            assertThat(products()).containsExactly(bread, milk).inOrder()
        }

    @Test
    fun `local picks win over the picks a refresh reports`() =
        runTest {
            fixture.givenStored()
            picking.savePick(ROUTE, 1001, Quantity(1, 0))
            val reported = testPick(sent = true)
            fixture.remotePicks.productsResult =
                Outcome.Success(listOf(bread.copy(pick = reported), milk.copy(pick = reported)))

            picking.refreshProducts(ROUTE)

            assertThat(products().map { it.pick?.quantity })
                .containsExactly(Quantity(1, 0), Quantity(2, 0))
                .inOrder()
            assertThat(products().map { it.pick?.sent }).containsExactly(false, true).inOrder()
        }

    @Test
    fun `a failed product refresh keeps the products`() =
        runTest {
            fixture.givenStored()
            fixture.remotePicks.productsResult = Outcome.Failure(AppError.Timeout)

            assertThat(picking.refreshProducts(ROUTE)).isEqualTo(Outcome.Failure(AppError.Timeout))

            assertThat(products()).containsExactly(bread, milk).inOrder()
        }

    @Test
    fun `a product refresh changes nothing when storing the picks fails`() =
        runTest {
            fixture.givenStored()
            fixture.failDeletesAndInserts("submitted_picks", "INSERT")
            fixture.remotePicks.productsResult = Outcome.Success(listOf(bread.copy(pick = testPick(sent = true))))

            val failure =
                try {
                    picking.refreshProducts(ROUTE)
                    null
                } catch (e: SQLiteException) {
                    e
                }

            assertThat(failure).isNotNull()
            assertThat(products()).containsExactly(bread, milk).inOrder()
        }

    @Test
    fun `products of a route that is not stored are refused`() =
        runTest {
            fixture.remotePicks.productsResult = Outcome.Success(listOf(bread))

            assertThat(picking.refreshProducts(ROUTE))
                .isEqualTo(Outcome.Failure(AppError.Api(ApiErrorCode.ROUTE_NOT_FOUND)))
        }

    @Test
    fun `none picked is refused and writes nothing`() =
        runTest {
            fixture.givenStored()
            picking.savePick(ROUTE, 1001, Quantity(0, 0))

            assertThat(picking.submit(ROUTE))
                .isEqualTo(Outcome.Failure(AppError.Api(ApiErrorCode.NOTHING_PICKED)))

            assertThat(pending()).isEmpty()
            assertThat(fixture.scheduler.scheduled).isEmpty()
        }

    @Test
    fun `a submit is stored and scheduled without the server`() =
        runTest {
            fixture.givenStored()
            picking.savePick(ROUTE, 1001, Quantity(2, 0))

            assertThat(picking.submit(ROUTE)).isEqualTo(Outcome.Success(Unit))

            assertThat(pending()).containsExactly(PendingSubmission(ROUTE, SubmissionState.PENDING, null))
            assertThat(fixture.scheduler.scheduled).containsExactly(ROUTE)
            assertThat(fixture.calls).isEmpty()
            assertThat(fixture.api.calls).isEmpty()
        }

    @Test
    fun `a submit after a lost lock claims the route again first`() =
        runTest {
            givenRefused(ApiErrorCode.LOCK_REQUIRED)

            assertThat(picking.submit(ROUTE)).isEqualTo(Outcome.Success(Unit))

            assertThat(fixture.calls.map { it.name }).containsExactly("lock")
            assertThat(fixture.api.calls).isEmpty()
            assertThat(pending()).containsExactly(PendingSubmission(ROUTE, SubmissionState.PENDING, null))
        }

    @Test
    fun `a lost lock that cannot be claimed again leaves the submission failed`() =
        runTest {
            givenRefused(ApiErrorCode.LOCK_REQUIRED)
            val refused = Outcome.Failure(AppError.Api(ApiErrorCode.ROUTE_ALREADY_SERVED))
            fixture.remotePicks.lockResult = refused

            assertThat(picking.submit(ROUTE)).isEqualTo(refused)

            assertThat(pending())
                .containsExactly(PendingSubmission(ROUTE, SubmissionState.FAILED, ApiErrorCode.LOCK_REQUIRED))
            assertThat(fixture.scheduler.scheduled).containsExactly(ROUTE)
        }

    @Test
    fun `trying again after another refusal needs no claim`() =
        runTest {
            givenRefused(ApiErrorCode.UNKNOWN_PRODUCT)

            assertThat(picking.submit(ROUTE)).isEqualTo(Outcome.Success(Unit))

            assertThat(fixture.calls).isEmpty()
            assertThat(fixture.api.calls).isEmpty()
        }

    private suspend fun givenRefused(code: ApiErrorCode) {
        fixture.givenStored()
        picking.savePick(ROUTE, 1001, Quantity(2, 0))
        picking.submit(ROUTE)
        fixture.remotePicks.submitResult = Outcome.Failure(AppError.Api(code))
        fixture.worker().doWork()
        fixture.calls.clear()
        fixture.api.clearCalls()
    }
}
