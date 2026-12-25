package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.network.dto.ProblemDto
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

private val CLIENT_ERRORS = 400..499
private const val FIRST_SERVER_ERROR = 500
private const val REQUEST_TIMEOUT = 408
private const val TOO_MANY_REQUESTS = 429

/** The only place where a network exception becomes an [AppError]. */
@Suppress("TooGenericExceptionCaught") // Last line of defence: an unknown failure must not crash the app.
internal suspend fun <T> safeApiCall(
    json: Json,
    block: suspend () -> T,
): Outcome<T> =
    try {
        Outcome.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        Outcome.Failure(e.toAppError(json))
    } catch (_: SocketTimeoutException) {
        // A subclass of IOException, so it comes first.
        Outcome.Failure(AppError.Timeout)
    } catch (_: IOException) {
        Outcome.Failure(AppError.Offline)
    } catch (e: Exception) {
        Outcome.Failure(AppError.Unexpected(e))
    }

private fun HttpException.toAppError(json: Json): AppError =
    when {
        code() >= FIRST_SERVER_ERROR -> AppError.ServerFailure
        code() == REQUEST_TIMEOUT || code() == TOO_MANY_REQUESTS -> AppError.ServerFailure
        code() in CLIENT_ERRORS -> AppError.Api(errorCode(json))
        else -> AppError.Unexpected(this)
    }

private fun HttpException.errorCode(json: Json): ApiErrorCode {
    val code =
        try {
            json.decodeFromString<ProblemDto>(response()?.errorBody()?.string().orEmpty()).code
        } catch (_: IOException) {
            // Thrown inside a catch block above, so it would escape safeApiCall.
            null
        } catch (_: SerializationException) {
            null
        }
    return ApiErrorCode.entries.firstOrNull { it.name == code } ?: ApiErrorCode.UNKNOWN
}
