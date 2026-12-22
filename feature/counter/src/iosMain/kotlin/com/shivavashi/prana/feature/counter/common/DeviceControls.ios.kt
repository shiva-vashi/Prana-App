package com.shivavashi.prana.feature.counter.common

import androidx.compose.runtime.Composable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/** The swipe from the left edge. */
@Composable
internal actual fun SystemBackHandler(onBack: () -> Unit) =
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), onBackCompleted = onBack)

internal actual val volumeKeysSupported: Boolean = false

@Composable
internal actual fun VolumeKeysEffect(enabled: Boolean, onUp: () -> Unit, onDown: () -> Unit) = Unit
