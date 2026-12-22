package com.shivavashi.prana.feature.counter.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalSoundEffect
import androidx.compose.ui.platform.SoundEffect

/** Plays the platform key-click sound. */
@Composable
internal expect fun rememberClickSound(): () -> Unit

/**
 * Device haptics: a short click per tap, a stronger pulse per quarter mala, a
 * long pulse per mala and a pattern for the goal.
 */
internal interface Haptics {
    fun tick()
    fun quarterReached()
    fun malaCompleted()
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

/**
 * App-wide tap feedback, driven by the global Click sound and Haptics settings:
 * every button plays the app's click when [sound] is on and a short vibration
 * when [haptics] is on. Compose calls this once per click (it replaces the
 * system touch sound Compose 1.13 plays by default).
 */
@Composable
fun AppTapFeedback(sound: Boolean, haptics: Boolean, content: @Composable () -> Unit) {
    val feedback = rememberTapFeedback(sound, haptics)
    val effect = remember(feedback) { TapEffect(feedback) }
    CompositionLocalProvider(LocalSoundEffect provides effect, content = content)
}

/**
 * Wraps the counter's tap controls. They give their own feedback from the
 * count's Click sound and Haptics settings (via [rememberTapFeedback]), which
 * can differ from the global ones, so the app-wide feedback is muted here to
 * avoid a double click or buzz.
 */
@Composable
internal fun CounterTapControls(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSoundEffect provides SilentClicks, content = content)
}

private class TapEffect(private val feedback: () -> Unit) : SoundEffect {
    override fun playClickSound() = feedback()
}

private object SilentClicks : SoundEffect {
    override fun playClickSound() = Unit
}
