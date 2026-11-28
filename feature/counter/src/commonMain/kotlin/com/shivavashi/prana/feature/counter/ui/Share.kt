package com.shivavashi.prana.feature.counter.ui

import androidx.compose.runtime.Composable

/** Opens the phone's share sheet with [text]. */
@Composable
internal expect fun rememberShareText(): (String) -> Unit
