package com.shivavashi.prana.feature.counter.common

import com.shivavashi.prana.common.error.AppError

/** User-facing error, decoupled from AppError. */
enum class UiError {
    Storage,
    Unknown,
}

internal fun AppError.toUiError(): UiError = when (this) {
    is AppError.Storage -> UiError.Storage
    else -> UiError.Unknown
}

internal val UiError.message: String
    get() = when (this) {
        UiError.Storage -> "Couldn't save — please try again."
        UiError.Unknown -> "Something went wrong."
    }
