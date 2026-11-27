package com.shivavashi.prana.common.error

/**
 * The single error type that crosses layer boundaries. The data layer maps raw
 * exceptions into one of these; nothing is silently swallowed (Section 6).
 */
sealed interface AppError {
    val cause: Throwable?

    data class Storage(override val cause: Throwable? = null) : AppError
    data class Network(override val cause: Throwable? = null) : AppError
    data class Validation(val message: String, override val cause: Throwable? = null) : AppError
    data class Unknown(override val cause: Throwable? = null) : AppError
}

/**
 * Result wrapper returned by use cases and repository writes. Prefer this over
 * throwing across a boundary.
 */
sealed interface Outcome<out T> {
    data class Success<out T>(val value: T) : Outcome<T>
    data class Failure(val error: AppError) : Outcome<Nothing>
}

inline fun <T> Outcome<T>.onSuccess(block: (T) -> Unit): Outcome<T> {
    if (this is Outcome.Success) block(value)
    return this
}

inline fun <T> Outcome<T>.onFailure(block: (AppError) -> Unit): Outcome<T> {
    if (this is Outcome.Failure) block(error)
    return this
}
