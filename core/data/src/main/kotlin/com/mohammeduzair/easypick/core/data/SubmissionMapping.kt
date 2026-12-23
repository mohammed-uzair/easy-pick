package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.database.EasyPickDatabase
import com.mohammeduzair.easypick.core.database.PendingSubmissionEntity
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.PendingSubmission
import com.mohammeduzair.easypick.core.model.Quantity

internal fun PendingSubmissionEntity.toModel() =
    PendingSubmission(
        routeNumber = routeNumber,
        state = state,
        errorCode = errorCode?.let { code -> ApiErrorCode.entries.find { it.name == code } ?: ApiErrorCode.UNKNOWN },
    )

/**
 * The complete pick list of a route by product number, because a submission replaces all of it:
 * what was sent before, overlaid with what was picked since.
 */
internal suspend fun EasyPickDatabase.picksToSend(routeNumber: Int): Map<Int, Quantity> {
    val sent =
        submittedPickDao().forRoute(routeNumber).associate { it.productNumber to Quantity(it.crates, it.pieces) }
    val unsent = pickDao().forRoute(routeNumber).associate { it.productNumber to Quantity(it.crates, it.pieces) }
    return sent + unsent
}
