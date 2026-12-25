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
import com.mohammeduzair.easypick.core.mockapi.Endpoint
import com.mohammeduzair.easypick.core.model.Pick
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.testing.testPick
import com.mohammeduzair.easypick.core.testing.testProduct
import com.mohammeduzair.easypick.core.testing.testRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Duration.Companion.milliseconds

@RunWith(AndroidJUnit4::class)
class OfflineFirstPickingRepositoryTest {
    private var fixture = DataFixture()
    private val picking get() = fixture.picking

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
            fixture.api.setProducts(ROUTE, listOf(bread.copy(pick = reported), milk.copy(pick = reported)))

            picking.refreshProducts(ROUTE)

            assertThat(products().map { it.pick?.quantity })
                .containsExactly(Quantity(1, 0), Quantity(2, 0))
                .inOrder()
            assertThat(products().map { it.pick?.sent }).containsExactly(false, true).inOrder()
        }

    @Test
    fun `the server's picks replace the stored ones when nothing is unsent`() =
        runTest {
            fixture.givenStored(products = listOf(bread.withSentPick(1), milk.withSentPick(1)))
            fixture.api.setProducts(ROUTE, listOf(bread.withSentPick(3), milk))

            picking.refreshProducts(ROUTE)

            assertThat(products().map { it.pick?.quantity })
                .containsExactly(Quantity(3, 0), null)
                .inOrder()
        }

    @Test
    fun `the server's picks replace nothing while a submission is waiting`() =
        runTest {
            fixture.givenStored(products = listOf(bread.withSentPick(1), milk.withSentPick(1)))
            picking.savePick(ROUTE, 1001, Quantity(2, 0))
            picking.submit(ROUTE)
            // Without the unsent rows, only the waiting submission protects what is stored.
            fixture.database.pickDao().clearRoute(ROUTE)
            fixture.api.setProducts(ROUTE, listOf(bread.withSentPick(3), milk))

            picking.refreshProducts(ROUTE)

            assertThat(products().map { it.pick?.quantity })
                .containsExactly(Quantity(1, 0), Quantity(1, 0))
                .inOrder()
        }

    @Test
    fun `a stored sent pick stays while another product has an unsent one`() =
        runTest {
            fixture.givenStored(products = listOf(bread.withSentPick(1), milk))
            picking.savePick(ROUTE, 1002, Quantity(2, 0))

            listOf(listOf(bread.withSentPick(3), milk), listOf(bread, milk)).forEach {
                fixture.api.setProducts(ROUTE, it)
                picking.refreshProducts(ROUTE)

                assertThat(products().map { product -> product.pick?.quantity })
                    .containsExactly(Quantity(1, 0), Quantity(2, 0))
                    .inOrder()
            }
        }

    @Test
    fun `an answer older than a submission that finished meanwhile does not undo it`() =
        runTest {
            fixture.givenStored(products = listOf(bread.withSentPick(1), milk))
            fixture.routes.claim(ROUTE)
            // The answer is decided before the action runs, so it still has the old amount.
            fixture.api.onCall(Endpoint.PRODUCTS) {
                runBlocking {
                    picking.savePick(ROUTE, 1001, Quantity(2, 0))
                    picking.submit(ROUTE)
                    fixture.worker().doWork()
                }
            }

            picking.refreshProducts(ROUTE)

            assertThat(pending()).isEmpty()
            assertThat(products().first().pick?.quantity).isEqualTo(Quantity(2, 0))
        }

    private fun Product.withSentPick(crates: Int) = copy(pick = testPick(Quantity(crates, 0), sent = true))

    @Test
    fun `a failed product refresh keeps the products`() =
        runTest {
            fixture.close()
            fixture = DataFixture(readTimeout = 200.milliseconds)
            fixture.givenStored()
            fixture.neverAnswer(Endpoint.PRODUCTS)

            assertThat(picking.refreshProducts(ROUTE)).isEqualTo(Outcome.Failure(AppError.Timeout))

            assertThat(products()).containsExactly(bread, milk).inOrder()
        }

    @Test
    fun `a product refresh changes nothing when storing the picks fails`() =
        runTest {
            fixture.givenStored()
            fixture.failDeletesAndInserts("submitted_picks", "INSERT")
            fixture.api.setProducts(ROUTE, listOf(bread.copy(pick = testPick(sent = true))))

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
            fixture.api.setRoutes(listOf(testRoute(ROUTE)))
            fixture.api.setProducts(ROUTE, listOf(bread))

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
            assertThat(fixture.api.calls).isEmpty()
        }

    @Test
    fun `a submit after a lost lock claims the route again first`() =
        runTest {
            givenRefused(ApiErrorCode.LOCK_REQUIRED)

            assertThat(picking.submit(ROUTE)).isEqualTo(Outcome.Success(Unit))

            assertThat(fixture.api.calls.map { it.endpoint }).containsExactly(Endpoint.LOCK)
            assertThat(pending()).containsExactly(PendingSubmission(ROUTE, SubmissionState.PENDING, null))
        }

    @Test
    fun `a lost lock that cannot be claimed again leaves the submission failed`() =
        runTest {
            givenRefused(ApiErrorCode.LOCK_REQUIRED)
            val refused = Outcome.Failure(AppError.Api(ApiErrorCode.ROUTE_ALREADY_SERVED))
            fixture.api.refuseNext(Endpoint.LOCK, 409, ApiErrorCode.ROUTE_ALREADY_SERVED.name)

            assertThat(picking.submit(ROUTE)).isEqualTo(refused)

            assertThat(pending())
                .containsExactly(PendingSubmission(ROUTE, SubmissionState.FAILED, ApiErrorCode.LOCK_REQUIRED))
            assertThat(fixture.scheduler.scheduled).containsExactly(ROUTE)
        }

    @Test
    fun `trying again after another refusal needs no claim`() =
        runTest {
            givenRefused(ApiErrorCode.UNKNOWN_PRODUCT, status = 422)

            assertThat(picking.submit(ROUTE)).isEqualTo(Outcome.Success(Unit))

            assertThat(fixture.api.calls).isEmpty()
        }

    private suspend fun givenRefused(
        code: ApiErrorCode,
        status: Int = 409,
    ) {
        fixture.givenStored()
        picking.savePick(ROUTE, 1001, Quantity(2, 0))
        picking.submit(ROUTE)
        fixture.api.refuseNext(Endpoint.SUBMIT, status, code.name)
        fixture.worker().doWork()
        fixture.api.clearCalls()
    }
}
