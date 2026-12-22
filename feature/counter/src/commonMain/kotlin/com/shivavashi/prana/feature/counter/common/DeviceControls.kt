package com.shivavashi.prana.feature.counter.common

import androidx.compose.runtime.Composable

/** Keeps the screen awake while this is on screen and [enabled]. */
@Composable
internal expect fun KeepScreenOn(enabled: Boolean)

/** While this is on screen, the system's back button or gesture calls [onBack] instead of leaving the page. */
@Composable
internal expect fun SystemBackHandler(onBack: () -> Unit)

/** Whether apps may use the volume keys. iOS doesn't allow it, so the setting is hidden there. */
internal expect val volumeKeysSupported: Boolean

/**
 * Takes over the volume keys while this is on screen and [enabled]. Each press
 * calls [onUp] or [onDown] once, however long the key is held.
 */
@Composable
internal expect fun VolumeKeysEffect(enabled: Boolean, onUp: () -> Unit, onDown: () -> Unit)
