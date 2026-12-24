package com.shivavashi.prana.feature.counter.common

import androidx.compose.runtime.Composable

/** While this is on screen, the system's back button or gesture calls [onBack] instead of leaving the page. */
@Composable
internal expect fun SystemBackHandler(onBack: () -> Unit)
