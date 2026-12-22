package com.shivavashi.prana.feature.counter.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.AudioToolbox.AudioServicesPlaySystemSound

@Composable
internal actual fun rememberClickSound(): () -> Unit = remember { { AudioServicesPlaySystemSound(KEYBOARD_CLICK) } }

/** The system keyboard "tock". */
private const val KEYBOARD_CLICK = 1104u
