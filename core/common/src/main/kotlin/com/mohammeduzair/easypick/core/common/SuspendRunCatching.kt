package com.mohammeduzair.easypick.core.common

import kotlin.coroutines.cancellation.CancellationException

/** Like `runCatching`, but a cancelled coroutine stays cancelled and errors of the runtime are not caught. */
suspend fun <T> suspendRunCatching(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (expected: Exception) {
        // Any failure of the block is the expected outcome that the caller asked to receive.
        Result.failure(expected)
    }
