package com.mohammeduzair.easypick.feature.picking

import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Quantity
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

/** One state per thing the screen can look like. Previews and screenshot tests both use them. */
internal object ProductsSamples {
    private val products =
        persistentListOf(
            ProductItem(
                1001,
                "Butter Croissant",
                PickStatus.PICKED,
                Quantity(2, 0),
                Quantity(4, 15),
                Quantity(6, 15),
            ),
            ProductItem(
                1002,
                "Seeded Sourdough Loaf, Sliced, Family Size",
                PickStatus.PARTIALLY_PICKED,
                Quantity(0, 6),
                Quantity(3, 0),
                Quantity(3, 6),
            ),
            ProductItem(
                2001,
                "Whole Milk",
                PickStatus.NOT_PICKED,
                Quantity(1, 2),
                Quantity(5, 0),
                Quantity(6, 2),
            ),
        )

    val loading = ProductsState(routeNumber = 140)
    val content =
        ProductsState(
            routeNumber = 140,
            routeName = "North Market",
            isLoading = false,
            products = products,
            pickedCount = 1,
            totalCount = 3,
        )
    val noMatch =
        content.copy(products = persistentListOf(), query = "999", filter = ListFilter(customerOnly = true))
    val empty = ProductsState(routeNumber = 140, isLoading = false)
    val offline = content.copy(error = AppError.Offline)
    val failed = empty.copy(error = AppError.Offline)
    val waiting = content.copy(submission = SubmissionState.PENDING)
    val notSent =
        content.copy(
            submission = SubmissionState.FAILED,
            submissionError = AppError.Api(ApiErrorCode.LOCK_REQUIRED),
        )

    /** [content] with the names the Arabic app shows. */
    val arabicContent: ProductsState
        get() {
            val names = listOf("كرواسون بالزبدة", "خبز العجين المخمر بالبذور، حجم عائلي", "حليب كامل الدسم")
            return content.copy(
                routeName = "سوق الشمال",
                products =
                    products.mapIndexed { index, item -> item.copy(name = names[index]) }.toImmutableList(),
            )
        }

    /** [notSent] with the names the Arabic app shows. */
    val arabicNotSent: ProductsState
        get() =
            arabicContent.copy(submission = notSent.submission, submissionError = notSent.submissionError)
    val nothingPicked = content.copy(dialog = ProductsDialog.NothingPicked)
    val confirmFinish = content.copy(dialog = ProductsDialog.ConfirmFinish(openCount = 2))
    val confirmLeave = content.copy(dialog = ProductsDialog.ConfirmLeave)
    val confirmDiscard = notSent.copy(dialog = ProductsDialog.ConfirmDiscard)
}
