package com.shivavashi.prana.feature.counter.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** Plays the platform key-click sound. */
@Composable
internal expect fun rememberClickSound(): () -> Unit

/** Device haptics: a short click per tap and a stronger pulse for the goal. */
internal interface Haptics {
    fun tick()
    fun goalReached()
}

@Composable
internal expect fun rememberHaptics(): Haptics

/** Tap feedback honoring the count's effective sound and haptics settings. */
@Composable
internal fun rememberTapFeedback(sound: Boolean, haptics: Boolean): () -> Unit {
    val click = rememberClickSound()
    val vibrate = rememberHaptics()
    return remember(sound, haptics, click, vibrate) {
        {
            if (haptics) vibrate.tick()
            if (sound) click()
        }
    }
}
