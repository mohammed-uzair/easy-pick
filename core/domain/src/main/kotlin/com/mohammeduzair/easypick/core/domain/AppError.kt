package com.mohammeduzair.easypick.core.domain

sealed interface AppError {
    data object Offline : AppError

    data object Timeout : AppError

    /** Any 5xx, 408 or 429: the server could not do it now, and the same request may work later. */
    data object ServerFailure : AppError

    /** The server refused the request (any other 4xx). Sending it again unchanged fails again. */
    data class Api(
        val code: ApiErrorCode,
    ) : AppError

    data class Unexpected(
        val cause: Throwable,
    ) : AppError
}

enum class ApiErrorCode {
    INVALID_REQUEST,
    ROUTE_NOT_FOUND,
    DEPOT_NOT_FOUND,
    ROUTE_LOCKED,
    ROUTE_ALREADY_SERVED,
    LOCK_REQUIRED,
    NOTHING_PICKED,
    UNKNOWN_PRODUCT,
    PAYLOAD_TOO_LARGE,
    UNKNOWN,
}
