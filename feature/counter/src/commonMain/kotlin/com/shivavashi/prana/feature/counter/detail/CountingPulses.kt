package com.shivavashi.prana.feature.counter.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.shivavashi.prana.designsystem.device.rememberHaptics
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.GroupProgress

/**
 * The vibrations for milestones, on top of the click of each tap. One tap gets
 * at most one of them: the goal or a completed group first (see
 * `CountChange.completesMala`), then the mala, then a quarter of one. Quarters are felt
 * only in eyes-closed counting.
 */
@Composable
internal fun CountingPulses(count: Count, state: CounterState) {
    val haptics = rememberHaptics()
    val target = remember(count.id) { TargetPulse() }
    LaunchedEffect(target, count.done) { target.onDone(count.done) }
    key(state.visits) {
        GoalReachedPulse(count) { if (state.haptics && target.isFirstAt(count.done)) haptics.celebrate() }
        GroupsCompletedPulse(state.memberGroups) { completed ->
            // The group may be updated before the count, so take the total it was completed with.
            val done = completed.counts.firstOrNull { it.id == count.id }?.done ?: count.done
            if (state.haptics && target.isFirstAt(done)) haptics.celebrate()
        }
    }
    PulseOnGrowth(state.malaPulses) { if (state.haptics) haptics.longPulse() }
    PulseOnGrowth(state.quarterPulses) { if (state.haptics && state.isEyesClosed) haptics.shortPulse() }
}

/** Lets a tap that reaches the goal and also completes a group vibrate only once. */
private class TargetPulse {
    private var pulsedAt: Int? = null

    fun isFirstAt(done: Int): Boolean {
        if (pulsedAt == done) return false
        pulsedAt = done
        return true
    }

    /** Once the total moves on, reaching the same number again is a new tap. */
    fun onDone(done: Int) {
        if (pulsedAt != done) pulsedAt = null
    }
}

/** Calls [pulse] the moment the goal is first crossed on this screen. */
@Composable
private fun GoalReachedPulse(count: Count, pulse: () -> Unit) {
    var previous by remember(count.id) { mutableStateOf<Boolean?>(null) }
    val reached = count.isGoalReached
    LaunchedEffect(reached) {
        if (previous == false && reached) pulse()
        previous = reached
    }
}

/** Calls [pulse] when any of this count's groups becomes completed while counting. */
@Composable
private fun GroupsCompletedPulse(groups: List<GroupProgress>, pulse: (GroupProgress) -> Unit) {
    val completed = groups.filter { it.isCompleted }.map { it.group.id }.toSet()
    var previous by remember { mutableStateOf<Set<Long>?>(null) }
    LaunchedEffect(completed) {
        val before = previous
        if (before != null) groups.firstOrNull { it.group.id in completed - before }?.let(pulse)
        previous = completed
    }
}

/** Calls [pulse] each time [pulses] grows. */
@Composable
private fun PulseOnGrowth(pulses: Int, pulse: () -> Unit) {
    var previous by remember { mutableIntStateOf(pulses) }
    LaunchedEffect(pulses) {
        if (pulses > previous) pulse()
        previous = pulses
    }
}
