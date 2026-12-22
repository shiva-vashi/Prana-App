package com.shivavashi.prana.feature.counter.common

import android.content.Context
import android.media.AudioManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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

/**
 * Drives the vibrator directly rather than View haptic feedback, so the user's
 * in-app toggle decides — not the system "touch feedback" setting — and taps
 * get a real click instead of the faint text-handle tick.
 */
@Composable
internal actual fun rememberHaptics(): Haptics {
    val context = LocalContext.current
    return remember(context) { VibratorHaptics(context.vibrator()) }
}

private class VibratorHaptics(private val vibrator: Vibrator?) : Haptics {
    override fun tick() {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
    }

    override fun quarterReached() {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        v.vibrate(VibrationEffect.createOneShot(QUARTER_MS, MAX_AMPLITUDE))
    }

    override fun malaCompleted() {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        v.vibrate(VibrationEffect.createOneShot(MALA_MS, MAX_AMPLITUDE))
    }

    override fun goalReached() {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        v.vibrate(VibrationEffect.createWaveform(GOAL_PATTERN, -1))
    }
}

private fun Context.vibrator(): Vibrator? =
    (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator

private const val CLICK_VOLUME = 1.0f
private const val QUARTER_MS = 70L
private const val MALA_MS = 150L
private const val MAX_AMPLITUDE = 255
private val GOAL_PATTERN = longArrayOf(0, 60, 80, 60, 80, 120)
