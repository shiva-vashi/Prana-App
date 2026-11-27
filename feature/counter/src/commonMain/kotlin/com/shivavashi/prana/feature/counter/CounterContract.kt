package com.shivavashi.prana.feature.counter

import com.shivavashi.prana.model.Goal
import com.shivavashi.prana.model.JapaSession

/** The three full-screen destinations in the bottom navigation bar. */
enum class CounterView { ADD, REMOVE, HISTORY }

/** Immutable UI state the screen renders (Section 7). */
data class CounterState(
    val todayCount: Int = 0,
    val dailyTarget: Int = Goal.DEFAULT_DAILY_TARGET,
    val totalDays: Int = Goal.DEFAULT_TOTAL_DAYS,
    val daysCompleted: Int = 0,
    val history: List<JapaSession> = emptyList(),
    val selectedView: CounterView = CounterView.ADD,
    val isLoading: Boolean = true,
    val showResetConfirm: Boolean = false,
    val showSettings: Boolean = false,
    val showEditCount: Boolean = false,
    val error: UiError? = null,
) {
    /** Progress toward today's target, 0f..1f. */
    val progress: Float
        get() = if (dailyTarget > 0) (todayCount.toFloat() / dailyTarget).coerceIn(0f, 1f) else 0f

    val isDailyTargetReached: Boolean
        get() = dailyTarget > 0 && todayCount >= dailyTarget

    val isGoalComplete: Boolean
        get() = totalDays > 0 && daysCompleted >= totalDays

    val canIncrement: Boolean get() = todayCount < dailyTarget

    val canDecrement: Boolean get() = todayCount > 0
}

/** User-facing error, decoupled from AppError. */
enum class UiError {
    Storage,
    Unknown,
}

/** Everything the user can do on the counter screen. */
sealed interface CounterIntent {
    data object Increment : CounterIntent
    data object Decrement : CounterIntent
    data class SelectView(val view: CounterView) : CounterIntent
    data object Reset : CounterIntent
    data object ConfirmReset : CounterIntent
    data object DismissReset : CounterIntent
    data object OpenSettings : CounterIntent
    data object DismissSettings : CounterIntent
    data class SaveGoal(val dailyTarget: Int, val totalDays: Int) : CounterIntent
    data object EditCount : CounterIntent
    data object DismissEditCount : CounterIntent
    data class SaveCount(val count: Int) : CounterIntent
    data object DismissError : CounterIntent
}
