package com.mohammeduzair.easypick.core.ui

import androidx.annotation.StringRes
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError

/** What the picker reads about an error. Never carries exception text. */
fun AppError.toUiText(): UiText = UiText.Resource(messageId())

@StringRes
private fun AppError.messageId(): Int =
    when (this) {
        AppError.Offline -> R.string.error_offline
        AppError.Timeout -> R.string.error_timeout
        AppError.ServerFailure -> R.string.error_server
        is AppError.Api -> code.messageId()
        is AppError.Unexpected -> R.string.error_unexpected
    }

@StringRes
private fun ApiErrorCode.messageId(): Int =
    when (this) {
        ApiErrorCode.INVALID_REQUEST -> R.string.error_invalid_request
        ApiErrorCode.ROUTE_NOT_FOUND -> R.string.error_route_not_found
        ApiErrorCode.DEPOT_NOT_FOUND -> R.string.error_depot_not_found
        ApiErrorCode.ROUTE_LOCKED -> R.string.error_route_locked
        ApiErrorCode.ROUTE_ALREADY_SERVED -> R.string.error_route_already_served
        ApiErrorCode.LOCK_REQUIRED -> R.string.error_lock_required
        ApiErrorCode.NOTHING_PICKED -> R.string.error_nothing_picked
        ApiErrorCode.UNKNOWN_PRODUCT -> R.string.error_unknown_product
        ApiErrorCode.PAYLOAD_TOO_LARGE -> R.string.error_payload_too_large
        ApiErrorCode.UNKNOWN -> R.string.error_refused
    }
