package com.shivavashi.prana

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.shivavashi.prana.feature.counter.more.AboutScreen
import com.shivavashi.prana.feature.counter.more.LicensesScreen
import com.shivavashi.prana.feature.counter.more.MoreDestination
import com.shivavashi.prana.feature.counter.more.MoreScreen
import com.shivavashi.prana.feature.counter.more.PrivacyScreen
import com.shivavashi.prana.feature.counter.navigation.CountListRoute
import com.shivavashi.prana.feature.counter.navigation.counterSection
import com.shivavashi.prana.feature.counter.navigation.popBackStackSafely
import kotlinx.serialization.Serializable

@Serializable
data object MoreRoute

@Serializable
data object PrivacyRoute

@Serializable
data object AboutRoute

@Serializable
data object LicensesRoute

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
        counterSection(navController, onOpenMore = { navController.navigate(MoreRoute) })
        moreSection(navController)
    }
}

/** App-level pages: More, Privacy policy, About, Licences. */
private fun NavGraphBuilder.moreSection(navController: NavController) {
    val back: () -> Unit = { navController.popBackStackSafely() }
    composable<MoreRoute> {
        MoreScreen(onBack = back) { destination ->
            when (destination) {
                MoreDestination.Privacy -> navController.navigate(PrivacyRoute)
                MoreDestination.About -> navController.navigate(AboutRoute)
                MoreDestination.Licenses -> navController.navigate(LicensesRoute)
            }
        }
    }
    composable<PrivacyRoute> { PrivacyScreen(onBack = back) }
    composable<AboutRoute> { AboutScreen(onBack = back) }
    composable<LicensesRoute> { LicensesScreen(onBack = back) }
}
