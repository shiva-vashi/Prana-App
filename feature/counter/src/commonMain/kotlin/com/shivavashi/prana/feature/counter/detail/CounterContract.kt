package com.shivavashi.prana.feature.counter.detail

import com.shivavashi.prana.feature.counter.UiError
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.JapaCount

enum class CounterDialog { EditCount, Settings, ConfirmReset }

data class CounterState(
    val count: JapaCount? = null,
    val settings: CounterSettings = CounterSettings(),
    val isLoading: Boolean = true,
    /** True once the count no longer exists (deleted elsewhere). */
    val isMissing: Boolean = false,
    val dialog: CounterDialog? = null,
    val error: UiError? = null,
) {
    val view: CounterViewMode get() = count?.effectiveView(settings) ?: settings.defaultView
    val sound: Boolean get() = count?.effectiveSound(settings) ?: settings.sound
    val haptics: Boolean get() = count?.effectiveHaptics(settings) ?: settings.haptics

    /** Big Minus counts down from the goal, so it can't run without one. */
    val needsGoal: Boolean get() = view == CounterViewMode.BIG_MINUS && count?.goal == null
}

sealed interface CounterIntent {
    /** One more japa done. In Big Minus this is the big − (remaining goes down). */
    data object Increment : CounterIntent

    /** Undo one japa. Done never goes below zero. */
    data object Decrement : CounterIntent
    data class OpenDialog(val dialog: CounterDialog) : CounterIntent
    data object DismissDialog : CounterIntent
    data class SaveDone(val done: Int) : CounterIntent
    data class SaveSettings(
        val goal: Int?,
        val view: CounterViewMode?,
        val sound: Boolean?,
        val haptics: Boolean?,
    ) : CounterIntent
    data object ConfirmReset : CounterIntent
    data object DismissError : CounterIntent
}
