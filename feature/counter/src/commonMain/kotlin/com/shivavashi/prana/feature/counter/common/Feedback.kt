package com.shivavashi.prana.feature.counter.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalSoundEffect
import androidx.compose.ui.platform.SoundEffect
import com.shivavashi.prana.designsystem.device.rememberTapFeedback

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

private object SilentClicks : SoundEffect {
    override fun playClickSound() = Unit
}
