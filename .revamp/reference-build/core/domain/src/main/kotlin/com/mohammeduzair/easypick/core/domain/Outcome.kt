package com.mohammeduzair.easypick.core.domain

/** What a repository returns. Repositories don't throw. */
sealed interface Outcome<out T> {
    data class Success<T>(
        val value: T,
    ) : Outcome<T>

    data class Failure(
        val error: AppError,
    ) : Outcome<Nothing>
}

inline fun <T, R> Outcome<T>.map(transform: (T) -> R): Outcome<R> =
    when (this) {
        is Outcome.Success -> Outcome.Success(transform(value))
        is Outcome.Failure -> this
    }

sealed interface AppError {
    data object Offline : AppError

    data object Timeout : AppError

    /** Any 5xx: the server failed, and the same request may work later. */
    data object ServerFailure : AppError

    /** The server refused the request (4xx). Sending it again unchanged fails again. */
    data class Api(
        val code: ApiErrorCode,
    ) : AppError

    data class Unexpected(
        val cause: Throwable,
    ) : AppError
}

enum class ApiErrorCode { DEPOT_CLOSED, UNKNOWN }
