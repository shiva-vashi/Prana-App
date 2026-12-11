package com.shivavashi.prana.feature.counter.common

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.error_storage
import com.shivavashi.prana.feature.counter.generated.resources.error_unknown
import org.jetbrains.compose.resources.StringResource

/** User-facing error, decoupled from AppError. */
enum class UiError {
    Storage,
    Unknown,
}

internal fun AppError.toUiError(): UiError = when (this) {
    is AppError.Storage -> UiError.Storage
    else -> UiError.Unknown
}

internal val UiError.message: StringResource
    get() = when (this) {
        UiError.Storage -> Res.string.error_storage
        UiError.Unknown -> Res.string.error_unknown
    }
