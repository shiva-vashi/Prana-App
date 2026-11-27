package com.shivavashi.prana

import androidx.compose.runtime.Composable
import com.shivavashi.prana.designsystem.theme.PranaTheme

/**
 * Root composable, shared across every platform target. Themes the app and
 * hands off to the navigation host (Section 6).
 */
@Composable
fun App() {
    PranaTheme {
        AppNavHost()
    }
}
