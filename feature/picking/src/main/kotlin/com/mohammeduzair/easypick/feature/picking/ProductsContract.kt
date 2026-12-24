package com.mohammeduzair.easypick.feature.picking

import androidx.compose.runtime.Immutable
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.ui.UiText
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import java.util.Locale

@Immutable
internal data class ProductItem(
    val number: Int,
    /** In the language the app is shown in. */
    val name: String,
    val status: PickStatus,
    val truckStock: Quantity,
    val freshLoad: Quantity,
    val totalStock: Quantity,
)

internal sealed interface ProductsDialog {
    data object NothingPicked : ProductsDialog

    data class ConfirmFinish(
        val openCount: Int,
    ) : ProductsDialog

    data object ConfirmLeave : ProductsDialog

    data object ConfirmDiscard : ProductsDialog
}

/** The defaults are the first frame. */
@Immutable
internal data class ProductsState(
    val routeNumber: Int = 0,
    /** In the language the app is shown in. */
    val routeName: String = "",
    /** A refresh is running and there is nothing to show yet. */
    val isLoading: Boolean = true,
    /** What the list shows: searched, filtered and sorted. */
    val products: ImmutableList<ProductItem> = persistentListOf(),
    /** Both counts are about the whole route, whatever the list shows. */
    val pickedCount: Int = 0,
    val totalCount: Int = 0,
    val query: String = "",
    val filter: ListFilter = ListFilter(),
    val isFilterOpen: Boolean = false,
    /** A refresh is running behind content. */
    val isRefreshing: Boolean = false,
    /** The last refresh failed. */
    val error: AppError? = null,
    val dialog: ProductsDialog? = null,
    /** Null unless the route was submitted and has not reached the server yet. */
    val submission: SubmissionState? = null,
    /** Why the server refused a failed submission. */
    val submissionError: AppError? = null,
    /** The route is being submitted or discarded. */
    val isBusy: Boolean = false,
    /** Leaving has to ask, because picks would stay behind unsent. */
    val needsLeaveConfirmation: Boolean = false,
)

internal sealed interface ProductsIntent {
    data class ProductClicked(
        val number: Int,
    ) : ProductsIntent

    data class SearchChanged(
        val text: String,
    ) : ProductsIntent

    data object SearchSubmitted : ProductsIntent

    data object FilterClicked : ProductsIntent

    data class FilterChanged(
        val filter: ListFilter,
    ) : ProductsIntent

    /** Closes the open dialog or the filter sheet. */
    data object DialogDismissed : ProductsIntent

    data object RefreshRequested : ProductsIntent

    data object FinishClicked : ProductsIntent

    data object FinishConfirmed : ProductsIntent

    data object TryAgainClicked : ProductsIntent

    /** Discard on the banner, which asks before anything is deleted. */
    data object DiscardRequested : ProductsIntent

    /** Discard in a dialog. */
    data object DiscardClicked : ProductsIntent

    data object BackClicked : ProductsIntent

    /** Also used to leave from the dialog that asks about unsent picks. */
    data object KeepAndLeaveClicked : ProductsIntent

    data object ScanClicked : ProductsIntent

    /** What the scanner read. */
    data class CodeScanned(
        val text: String,
    ) : ProductsIntent

    /** Search and sorting use the names that are shown, messages the digits of the language. */
    data class LanguageChanged(
        val locale: Locale,
    ) : ProductsIntent
}

internal sealed interface ProductsEffect {
    data class OpenPick(
        val productNumber: Int,
    ) : ProductsEffect

    data object OpenScanner : ProductsEffect

    /** Leaves the route. The message is shown on whatever screen comes next. */
    data class Close(
        val message: UiText? = null,
    ) : ProductsEffect

    data class ShowMessage(
        val message: UiText,
    ) : ProductsEffect
}
