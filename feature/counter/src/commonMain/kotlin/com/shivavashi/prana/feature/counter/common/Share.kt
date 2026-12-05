package com.shivavashi.prana.feature.counter.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.shivavashi.prana.feature.counter.more.rememberPlatformActions

/**
 * Opens the phone's share sheet with the given text. Uses the same platform
 * code as the More page ([com.shivavashi.prana.feature.counter.more.PlatformActions.shareText]),
 * so each platform has one share implementation.
 */
@Composable
internal fun rememberShareText(): (String) -> Unit {
    val actions = rememberPlatformActions()
    return remember(actions) { actions::shareText }
}
