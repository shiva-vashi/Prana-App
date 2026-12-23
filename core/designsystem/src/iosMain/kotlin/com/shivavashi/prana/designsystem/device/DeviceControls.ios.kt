package com.shivavashi.prana.designsystem.device

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import com.shivavashi.prana.designsystem.presentShareSheet
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIApplication

@Composable
actual fun KeepScreenOn(enabled: Boolean) {
    DisposableEffect(enabled) {
        if (enabled) changeScreenHolders(by = 1)
        onDispose { if (enabled) changeScreenHolders(by = -1) }
    }
}

/** How many pages keep the screen on: the next page opens before the last one is gone. */
private var screenHolders = 0

private fun changeScreenHolders(by: Int) {
    screenHolders += by
    UIApplication.sharedApplication.idleTimerDisabled = screenHolders > 0
}

@Composable
actual fun rememberReduceMotion(): Boolean = remember { UIAccessibilityIsReduceMotionEnabled() }

@Composable
actual fun rememberShareText(): (String) -> Unit = remember { { text -> presentShareSheet(text) } }
