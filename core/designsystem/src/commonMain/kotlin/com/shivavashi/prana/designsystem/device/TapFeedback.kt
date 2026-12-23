package com.shivavashi.prana.designsystem.device

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalSoundEffect
import androidx.compose.ui.platform.SoundEffect

/** Plays the platform key-click sound. */
@Composable
internal expect fun rememberClickSound(): () -> Unit

/** What a tap gives: the click if [sound] is on and a short vibration if [haptics] is on. */
@Composable
fun rememberTapFeedback(sound: Boolean, haptics: Boolean): () -> Unit {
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

private class TapEffect(private val feedback: () -> Unit) : SoundEffect {
    override fun playClickSound() = feedback()
}
