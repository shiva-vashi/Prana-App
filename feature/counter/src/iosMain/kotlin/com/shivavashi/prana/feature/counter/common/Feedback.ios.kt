package com.shivavashi.prana.feature.counter.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.AudioToolbox.AudioServicesPlaySystemSound
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType

@Composable
internal actual fun rememberClickSound(): () -> Unit = remember { { AudioServicesPlaySystemSound(KEYBOARD_CLICK) } }

@Composable
internal actual fun rememberHaptics(): Haptics = remember { IosHaptics() }

private class IosHaptics : Haptics {
    private val tap = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium)
    private val quarter = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleRigid)
    private val mala = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleHeavy)
    private val goal = UINotificationFeedbackGenerator()

    override fun tick() {
        tap.impactOccurred()
    }

    override fun quarterReached() {
        quarter.impactOccurred()
    }

    override fun malaCompleted() {
        mala.impactOccurred()
    }

    override fun goalReached() {
        goal.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
    }
}

/** The system keyboard "tock". */
private const val KEYBOARD_CLICK = 1104u
