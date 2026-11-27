package com.shivavashi.prana

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.shivavashi.prana.feature.counter.CountListRoute
import com.shivavashi.prana.feature.counter.counterSection

/**
 * The single NavHost (Section 6). Each feature contributes its own graph via a
 * NavGraphBuilder extension; the app wires them together and owns navigation.
 */
@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = CountListRoute,
    ) {
        counterSection(navController)
    }
}
