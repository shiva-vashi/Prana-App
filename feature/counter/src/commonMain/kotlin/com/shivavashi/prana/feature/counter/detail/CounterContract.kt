package com.shivavashi.prana.feature.counter.detail

import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.feature.counter.common.Undoable
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountSettings
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.GroupProgress

enum class CounterDialog { EditCount, Settings, ConfirmReset, Groups, NewGroup }

data class CounterState(
    val count: Count? = null,
    val settings: CounterSettings = CounterSettings(),
    val isLoading: Boolean = true,
    /** True once the count no longer exists (deleted elsewhere). */
    val isMissing: Boolean = false,
    /** Every group (by name); the ones holding this count are [memberGroups]. */
    val groups: List<GroupProgress> = emptyList(),
    val dialog: CounterDialog? = null,
    /**
     * Grows each time the page starts to follow what is stored again. What changed in between is no milestone, so
     * nothing vibrates for it.
     */
    val visits: Int = 0,
    /** Grows each time counting up completes a mala; the screen vibrates when it does. */
    val malaPulses: Int = 0,
    /** Grows each time counting up reaches 27, 54 or 81 in a mala; felt only with eyes closed. */
    val quarterPulses: Int = 0,
    /** The dark full-screen mode that counts with gestures instead of buttons. */
    val isEyesClosed: Boolean = false,
    /** The last reset, kept so the snackbar can undo it. */
    val undoable: Undoable.Reset? = null,
    val error: UiError? = null,
) {
    val view: CounterViewMode get() = count?.effectiveView(settings) ?: settings.defaultView
    val sound: Boolean get() = count?.effectiveSound(settings) ?: settings.sound
    val haptics: Boolean get() = count?.effectiveHaptics(settings) ?: settings.haptics

    /** Big Minus counts down from the goal, so it can't run without one. */
    val needsGoal: Boolean get() = view == CounterViewMode.BIG_MINUS && count?.goal == null

    val keepsScreenOn: Boolean get() = settings.keepScreenOn && count?.isCompleted == false

    /** Eyes-closed counting needs a count that can be counted: not locked, and not Big Minus without a goal. */
    val canCountEyesClosed: Boolean get() = count?.isCompleted == false && !needsGoal

    /** Whether the volume keys count now, rather than change the volume. */
    val countsWithVolumeKeys: Boolean
        get() = settings.volumeKeys && count?.isCompleted == false && !needsGoal && dialog == null

    val memberGroups: List<GroupProgress>
        get() = count?.let { c -> groups.filter { p -> p.counts.any { it.id == c.id } } }.orEmpty()
}

sealed interface CounterIntent {
    /** One more japa done. In Big Minus this is the big − (remaining goes down). */
    data object Increment : CounterIntent

    /** Undo one japa. Done never goes below zero. */
    data object Decrement : CounterIntent
    data object OpenEyesClosed : CounterIntent
    data object CloseEyesClosed : CounterIntent
    data class OpenDialog(val dialog: CounterDialog) : CounterIntent
    data object DismissDialog : CounterIntent
    data class SaveDone(val done: Int) : CounterChange
    data class SaveSettings(val settings: CountSettings) : CounterChange
    data object ConfirmReset : CounterChange
    data object UndoReset : CounterIntent
    data object ClearUndo : CounterIntent
    data class SaveGroups(val groupIds: Set<Long>) : CounterChange
    data class CreateGroup(val input: GroupInput) : CounterChange
    data object DismissError : CounterIntent
}

/** A dialog's answer: closes the dialog and saves. */
sealed interface CounterChange : CounterIntent
