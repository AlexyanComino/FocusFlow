package com.example.focusflow.core

/** Error model used in every `Result.failure` returned by repositories. */
sealed class AppError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class Network(cause: Throwable? = null) :
        AppError("Network error. Check your connection and try again.", cause)

    class AuthExpired(cause: Throwable? = null) :
        AppError("Your session has expired. Please sign in again.", cause)

    class Validation(message: String) : AppError(message)

    class Unknown(cause: Throwable? = null) :
        AppError(cause?.message ?: "Something went wrong.", cause)
}
