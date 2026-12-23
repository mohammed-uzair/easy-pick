package com.mohammeduzair.easypick.feature.depots

import androidx.compose.runtime.Immutable
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.model.Depot
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/** The defaults are the first frame. */
@Immutable
internal data class DepotsState(
    /** What the list shows: the depots that match [query]. */
    val depots: ImmutableList<Depot> = persistentListOf(),
    /** All depots, so that "nothing matches" differs from "there are none". */
    val totalCount: Int = 0,
    val query: String = "",
    /** A refresh is running and there is nothing to show yet. */
    val isLoading: Boolean = true,
    /** A refresh is running behind content. */
    val isRefreshing: Boolean = false,
    /** The last refresh failed. */
    val error: AppError? = null,
    val selectingCode: String? = null,
)

internal sealed interface DepotsIntent {
    data class SearchChanged(
        val text: String,
    ) : DepotsIntent

    data class DepotClicked(
        val code: String,
    ) : DepotsIntent

    data object RefreshRequested : DepotsIntent

    data object RetryClicked : DepotsIntent
}

internal sealed interface DepotsEffect {
    data class OpenDetail(
        val code: String,
    ) : DepotsEffect

    data class ShowMessage(
        val error: AppError,
    ) : DepotsEffect
}

@Immutable
internal data class DepotDetailState(
    val code: String = "",
    val name: String = "",
)

internal sealed interface DepotDetailIntent {
    data object ActionsClicked : DepotDetailIntent
}

internal sealed interface DepotDetailEffect {
    data class OpenActions(
        val code: String,
    ) : DepotDetailEffect
}
