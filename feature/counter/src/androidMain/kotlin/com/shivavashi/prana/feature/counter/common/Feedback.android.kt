package com.shivavashi.prana.feature.counter.common

import android.content.Context
import android.media.AudioManager
import android.os.Build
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
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ->
                v.vibrate(VibrationEffect.createOneShot(TICK_MS, VibrationEffect.DEFAULT_AMPLITUDE))
            else ->
                @Suppress("DEPRECATION")
                v.vibrate(TICK_MS)
        }
    }

    override fun malaCompleted() {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createOneShot(MALA_MS, MAX_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(MALA_MS)
        }
    }

    override fun goalReached() {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createWaveform(GOAL_PATTERN, -1))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(GOAL_PATTERN, -1)
        }
    }
}

private fun Context.vibrator(): Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
} else {
    @Suppress("DEPRECATION")
    getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
}

private const val CLICK_VOLUME = 1.0f
private const val TICK_MS = 20L
private const val MALA_MS = 150L
private const val MAX_AMPLITUDE = 255
private val GOAL_PATTERN = longArrayOf(0, 60, 80, 60, 80, 120)
