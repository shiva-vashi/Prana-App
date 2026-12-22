package com.shivavashi.prana.feature.counter.common

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalView

@Composable
internal actual fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
internal actual fun SystemBackHandler(onBack: () -> Unit) = BackHandler(onBack = onBack)

internal actual val volumeKeysSupported: Boolean = true

@Composable
internal actual fun VolumeKeysEffect(enabled: Boolean, onUp: () -> Unit, onDown: () -> Unit) {
    val currentUp by rememberUpdatedState(onUp)
    val currentDown by rememberUpdatedState(onDown)
    DisposableEffect(enabled) {
        val listener: ((Boolean) -> Unit)? = if (enabled) {
            { up -> if (up) currentUp() else currentDown() }
        } else {
            null
        }
        if (listener != null) VolumeKeys.listener = listener
        onDispose { if (VolumeKeys.listener === listener) VolumeKeys.listener = null }
    }
}

/**
 * Hands the activity's volume keys to the counter screen. Dialogs have their own
 * window, so their key presses never get here. Main thread only.
 */
object VolumeKeys {
    /** Called with true for volume up; null when the keys should change the volume. */
    internal var listener: ((up: Boolean) -> Unit)? = null

    /** Keys whose press was used here, so their repeats and release are too. */
    private val held = mutableSetOf<Int>()

    /** Returns true if [event] was used; otherwise the system should handle it. */
    fun onKeyEvent(event: KeyEvent): Boolean {
        val key = event.keyCode
        if (key != KeyEvent.KEYCODE_VOLUME_UP && key != KeyEvent.KEYCODE_VOLUME_DOWN) return false
        return when {
            event.action == KeyEvent.ACTION_UP -> held.remove(key)
            event.repeatCount > 0 -> key in held
            else -> press(key)
        }
    }

    private fun press(key: Int): Boolean {
        val target = listener
        // A press whose release went elsewhere (a dialog opened) must not linger.
        if (target == null) held.remove(key) else held.add(key)
        target?.invoke(key == KeyEvent.KEYCODE_VOLUME_UP)
        return target != null
    }
}
