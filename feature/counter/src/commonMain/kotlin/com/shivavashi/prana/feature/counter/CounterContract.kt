package com.shivavashi.prana.feature.counter

import com.shivavashi.prana.model.JapaSession

/** Immutable UI state the screen renders (Section 7). */
data class CounterState(
    val todayCount: Int = 0,
    val history: List<JapaSession> = emptyList(),
    val isLoading: Boolean = true,
    val showResetConfirm: Boolean = false,
    val error: UiError? = null,
)

/** User-facing error, decoupled from AppError. */
enum class UiError {
    Storage,
    Unknown,
}

/** Everything the user can do on the counter screen. */
sealed interface CounterIntent {
    data object Increment : CounterIntent
    data object Reset : CounterIntent
    data object ConfirmReset : CounterIntent
    data object DismissReset : CounterIntent
    data object DismissError : CounterIntent
}
