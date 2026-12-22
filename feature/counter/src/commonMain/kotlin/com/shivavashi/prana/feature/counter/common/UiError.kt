package com.shivavashi.prana.feature.counter.common

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.error_storage
import org.jetbrains.compose.resources.StringResource

/** User-facing error, decoupled from AppError. */
enum class UiError {
    Storage,
}

internal fun AppError.toUiError(): UiError = when (this) {
    is AppError.Storage -> UiError.Storage
}

internal val UiError.message: StringResource
    get() = when (this) {
        UiError.Storage -> Res.string.error_storage
    }
