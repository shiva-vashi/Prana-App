package com.shivavashi.prana.feature.counter.common

import android.content.Context
import android.media.AudioManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberClickSound(): () -> Unit {
    val context = LocalContext.current
    return remember(context) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        // Played on the system stream at full effect volume, so it follows the phone's system volume.
        { audio?.playSoundEffect(AudioManager.FX_KEY_CLICK, CLICK_VOLUME) }
    }
}

private const val CLICK_VOLUME = 1.0f
