package com.mohammeduzair.easypick.feature.home

import androidx.compose.runtime.Immutable
import com.mohammeduzair.easypick.core.domain.AppError
import kotlinx.datetime.LocalDate

/** The defaults are the first frame. */
@Immutable
internal data class HomeState(
    /** There are no routes to count yet, and they are being fetched. */
    val isLoading: Boolean = true,
    /** Empty until the settings are read. */
    val depotCode: String = "",
    val date: LocalDate = LocalDate.fromEpochDays(0),
    val servedCount: Int = 0,
    val totalCount: Int = 0,
    /** The route to go on with: held by this device and not finished. */
    val continueRoute: Int? = null,
    /** Submitted routes that have not reached the server yet. */
    val waitingCount: Int = 0,
    /** Submitted routes that the server refused. */
    val failedCount: Int = 0,
    val error: AppError? = null,
)

internal enum class HomeShortcut { ROUTES, STATISTICS, SETTINGS }

internal sealed interface HomeIntent {
    data object ScreenResumed : HomeIntent

    data object RetryClicked : HomeIntent

    data class ContinueClicked(
        val number: Int,
    ) : HomeIntent

    data class ShortcutClicked(
        val shortcut: HomeShortcut,
    ) : HomeIntent
}

internal sealed interface HomeEffect {
    data class OpenProducts(
        val number: Int,
    ) : HomeEffect

    data class Open(
        val shortcut: HomeShortcut,
    ) : HomeEffect
}
