package com.shivavashi.prana.feature.counter.ui

import androidx.compose.runtime.Composable
import com.shivavashi.prana.designsystem.presentShareSheet

@Composable
internal actual fun rememberShareText(): (String) -> Unit = ::presentShareSheet
