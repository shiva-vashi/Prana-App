package com.shivavashi.prana.designsystem.device

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType

@Composable
actual fun rememberHaptics(): Haptics = remember { IosHaptics() }

private class IosHaptics : Haptics {
    private val tap = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium)
    private val short = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleRigid)
    private val long = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleHeavy)
    private val success = UINotificationFeedbackGenerator()

    override fun tick() = tap.impactOccurred()

    override fun shortPulse() = short.impactOccurred()

    override fun longPulse() = long.impactOccurred()

    override fun celebrate() =
        success.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
}
