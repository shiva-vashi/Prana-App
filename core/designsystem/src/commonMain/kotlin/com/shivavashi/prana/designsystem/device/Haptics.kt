package com.shivavashi.prana.designsystem.device

import androidx.compose.runtime.Composable

/** Vibrations, from the faintest to the most noticeable. Callers check the user's Haptics setting. */
interface Haptics {
    /** A short click, for a tap. */
    fun tick()

    /** Short and stronger than a click: a small milestone or a change to notice with eyes closed. */
    fun shortPulse()

    /** A long pulse, for a completed mala or session. */
    fun longPulse()

    /** Several pulses in a row, for a reached goal. */
    fun celebrate()
}

@Composable
expect fun rememberHaptics(): Haptics
