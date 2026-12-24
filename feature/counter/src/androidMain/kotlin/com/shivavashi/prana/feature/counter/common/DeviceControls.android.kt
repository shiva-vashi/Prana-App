package com.shivavashi.prana.feature.counter.common

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

@Composable
internal actual fun SystemBackHandler(onBack: () -> Unit) = BackHandler(onBack = onBack)
