package com.shivavashi.prana.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * The single theming entry point for the whole app (Section 14/24). Every screen
 * is wrapped in this so light/dark and the brand palette stay consistent.
 */
@Composable
fun PranaTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
