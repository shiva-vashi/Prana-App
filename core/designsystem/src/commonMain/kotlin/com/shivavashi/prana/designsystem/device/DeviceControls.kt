package com.shivavashi.prana.designsystem.device

import androidx.compose.runtime.Composable

/** Keeps the screen awake while this is on screen and [enabled]. */
@Composable
expect fun KeepScreenOn(enabled: Boolean)

/** Whether the user asked the phone for less motion ("Remove animations", "Reduce Motion"). */
@Composable
expect fun rememberReduceMotion(): Boolean

/** Opens the phone's share sheet with the given text. */
@Composable
expect fun rememberShareText(): (String) -> Unit
