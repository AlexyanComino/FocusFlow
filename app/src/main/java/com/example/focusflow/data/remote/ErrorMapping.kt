package com.example.focusflow.data.remote

import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import com.example.focusflow.core.AppError
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

fun Throwable.toAppError(): AppError = when (this) {
    is AppError -> this
    is HttpRequestException, is IOException -> AppError.Network(this)
    is AuthRestException -> authErrorToAppError(errorCode, this)
    is RestException -> httpStatusToAppError(statusCode, this)
    else -> AppError.Unknown(this)
}

internal fun httpStatusToAppError(status: Int, cause: Throwable): AppError = when (status) {
    401 -> AppError.AuthExpired(cause)
    409 -> AppError.Validation("This item already exists.")
    else -> AppError.Unknown(cause)
}

/** Sign-in and account errors the user can act on; the rest stay generic. */
internal fun authErrorToAppError(code: AuthErrorCode?, cause: Throwable): AppError = when (code) {
    AuthErrorCode.InvalidCredentials -> AppError.Validation("Wrong email or password.")
    AuthErrorCode.EmailNotConfirmed -> AppError.Validation("Confirm your email, then sign in.")
    AuthErrorCode.UserAlreadyExists -> AppError.Validation("An account with this email already exists.")
    AuthErrorCode.WeakPassword -> AppError.Validation("This password is too weak.")
    AuthErrorCode.SamePassword -> AppError.Validation("Choose a password different from the current one.")
    AuthErrorCode.ReauthenticationNeeded -> AppError.Validation("Sign out and in again, then retry.")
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
