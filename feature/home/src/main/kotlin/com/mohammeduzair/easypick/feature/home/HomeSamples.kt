package com.mohammeduzair.easypick.feature.home

import com.mohammeduzair.easypick.core.domain.AppError
import kotlinx.datetime.LocalDate

/** One state per thing the screen can show, for previews and screenshot tests. */
internal object HomeSamples {
    val loading = HomeState(depotCode = "101", date = LocalDate(2026, 3, 14))
    val content = loading.copy(isLoading = false, servedCount = 3, totalCount = 8)
    val continuing = content.copy(continueRoute = 140)
    val waiting = continuing.copy(waitingCount = 2, failedCount = 1)
    val offline = content.copy(error = AppError.Offline)
    val empty = loading.copy(isLoading = false)
}
