package com.shivavashi.prana.designsystem.device

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Drives the vibrator directly rather than View haptic feedback, so the user's
 * in-app toggle decides — not the system "touch feedback" setting — and taps
 * get a real click instead of the faint text-handle tick.
 */
@Composable
actual fun rememberHaptics(): Haptics {
    val context = LocalContext.current
    return remember(context) { VibratorHaptics(context.vibrator()) }
}

private class VibratorHaptics(private val vibrator: Vibrator?) : Haptics {
    override fun tick() = play(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))

    override fun shortPulse() = play(VibrationEffect.createOneShot(SHORT_MS, MAX_AMPLITUDE))

    override fun longPulse() = play(VibrationEffect.createOneShot(LONG_MS, MAX_AMPLITUDE))

    override fun celebrate() = play(VibrationEffect.createWaveform(CELEBRATE_PATTERN, -1))

    private fun play(effect: VibrationEffect) {
        vibrator?.takeIf { it.hasVibrator() }?.vibrate(effect)
    }
}

private fun Context.vibrator(): Vibrator? =
    (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator

private const val SHORT_MS = 70L
private const val LONG_MS = 150L
private const val MAX_AMPLITUDE = 255
private val CELEBRATE_PATTERN = longArrayOf(0, 60, 80, 60, 80, 120)
