package com.mohammeduzair.easypick.feature.routes

import androidx.compose.runtime.Immutable
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.ui.UiText
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
internal data class RouteItem(
    val number: Int,
    /** In the language the app is shown in. */
    val name: String,
    val status: RouteStatus,
    val lock: RouteLock,
    /** Null unless picks of the route are still on their way to the server. */
    val submission: SubmissionState?,
)

internal sealed interface RoutesDialog {
    val number: Int

    data class ConfirmClaim(
        override val number: Int,
    ) : RoutesDialog

    data class AlreadyServed(
        override val number: Int,
    ) : RoutesDialog

    data class LockedByOther(
        override val number: Int,
    ) : RoutesDialog
}

/** The defaults are the first frame. */
@Immutable
internal data class RoutesState(
    /** A refresh is running and there is nothing to show yet. */
    val isLoading: Boolean = true,
    /** What the list shows: searched, filtered and sorted. */
    val routes: ImmutableList<RouteItem> = persistentListOf(),
    val servedCount: Int = 0,
    val servingCount: Int = 0,
    /** All routes, so that "nothing matches" differs from "there are none". */
    val totalCount: Int = 0,
    val query: String = "",
    val filter: ListFilter = ListFilter(),
    val isFilterOpen: Boolean = false,
    /** A refresh is running behind content. */
    val isRefreshing: Boolean = false,
    /** The last refresh failed. */
    val error: AppError? = null,
    val dialog: RoutesDialog? = null,
    val claimingRoute: Int? = null,
)

internal sealed interface RoutesIntent {
    data class RouteClicked(
        val number: Int,
    ) : RoutesIntent

    data class ClaimConfirmed(
        val number: Int,
    ) : RoutesIntent

    /** A link named this route. It is offered, never claimed. */
    data class LinkOpened(
        val number: Int,
    ) : RoutesIntent

    /** Closes the open dialog or the filter sheet. */
    data object DialogDismissed : RoutesIntent

    data class SearchChanged(
        val text: String,
    ) : RoutesIntent

    data object FilterClicked : RoutesIntent

    data class FilterChanged(
        val filter: ListFilter,
    ) : RoutesIntent

    data object RefreshRequested : RoutesIntent

    data object RetryClicked : RoutesIntent

    data object ScanClicked : RoutesIntent

    /** The text the scanner read from a code. */
    data class CodeScanned(
        val text: String,
    ) : RoutesIntent

    /** What the speech recogniser heard. */
    data class Spoken(
        val text: String,
    ) : RoutesIntent

    /** Search and sorting use the names that are shown. */
    data class LanguageChanged(
        val arabic: Boolean,
    ) : RoutesIntent
}

internal sealed interface RoutesEffect {
    data class OpenProducts(
        val number: Int,
    ) : RoutesEffect

    data object OpenScanner : RoutesEffect

    data class ShowMessage(
        val message: UiText,
    ) : RoutesEffect

    /** A number, not a text: the screen writes it in the digits of the app language. */
    data class ShowUnknownRoute(
        val number: Int,
    ) : RoutesEffect
}
