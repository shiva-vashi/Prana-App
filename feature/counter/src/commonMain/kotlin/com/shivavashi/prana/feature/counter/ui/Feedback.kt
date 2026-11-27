package com.shivavashi.prana.feature.counter.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/** Plays the platform key-click sound. */
@Composable
internal expect fun rememberClickSound(): () -> Unit

/** Tap feedback honoring the count's effective sound and haptics settings. */
@Composable
internal fun rememberTapFeedback(sound: Boolean, haptics: Boolean): () -> Unit {
    val click = rememberClickSound()
    val haptic = LocalHapticFeedback.current
    return remember(sound, haptics, click, haptic) {
        {
            if (haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (sound) click()
        }
    }
}
