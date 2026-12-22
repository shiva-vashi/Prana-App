package com.shivavashi.prana.feature.counter.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import platform.UIKit.UIApplication

@Composable
internal actual fun KeepScreenOn(enabled: Boolean) {
    DisposableEffect(enabled) {
        UIApplication.sharedApplication.idleTimerDisabled = enabled
        onDispose { UIApplication.sharedApplication.idleTimerDisabled = false }
    }
}

internal actual val volumeKeysSupported: Boolean = false

@Composable
internal actual fun VolumeKeysEffect(enabled: Boolean, onUp: () -> Unit, onDown: () -> Unit) = Unit
