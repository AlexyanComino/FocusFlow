package com.example.focusflow.data.remote

import com.example.focusflow.core.AppError
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

fun Throwable.toAppError(): AppError = when (this) {
    is AppError -> this
    is HttpRequestException, is IOException -> AppError.Network(this)
    is RestException -> httpStatusToAppError(statusCode, this)
    else -> AppError.Unknown(this)
}

internal fun httpStatusToAppError(status: Int, cause: Throwable): AppError = when (status) {
    401 -> AppError.AuthExpired(cause)
    409 -> AppError.Validation("This item already exists.")
    else -> AppError.Unknown(cause)
}

/** Like `runCatching`, but maps failures to [AppError] and never swallows cancellation. */
inline fun <T> runCatchingApp(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e.toAppError())
}
