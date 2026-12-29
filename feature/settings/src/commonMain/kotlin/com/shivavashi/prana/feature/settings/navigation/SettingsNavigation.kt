package com.shivavashi.prana.feature.settings.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.shivavashi.prana.designsystem.navigation.navigateOnce
import com.shivavashi.prana.feature.settings.AboutScreen
import com.shivavashi.prana.feature.settings.LicensesScreen
import com.shivavashi.prana.feature.settings.MoreDestination
import com.shivavashi.prana.feature.settings.MoreScreen
import com.shivavashi.prana.feature.settings.PrivacyScreen
import com.shivavashi.prana.feature.settings.SettingsFields
import com.shivavashi.prana.feature.settings.SettingsScreen
import kotlinx.serialization.Serializable

/** The More page, which leads to all the others. */
@Serializable
data object MoreRoute

@Serializable
data object SettingsRoute

@Serializable
data object PrivacyRoute

@Serializable
data object AboutRoute

@Serializable
data object LicensesRoute

/** Opens the pages of other features that More leads to. */
class OpenOtherPages(
    val shortcuts: () -> Unit,
    val reminders: () -> Unit,
    val backup: () -> Unit,
    val cleanup: () -> Unit,
    val crashReport: () -> Unit,
)

/** The feature's navigation entry point. [settingsFields] are shown on the Settings page. */
fun NavGraphBuilder.settingsSection(
    navController: NavController,
    settingsFields: SettingsFields,
    others: OpenOtherPages,
    hasCrashReport: @Composable () -> Boolean,
    onBack: () -> Unit,
) {
    val open: (MoreDestination) -> Unit = { destination ->
        when (destination) {
            MoreDestination.CrashReport -> others.crashReport()
            MoreDestination.Settings -> navController.navigateOnce(SettingsRoute)
            MoreDestination.Shortcuts -> others.shortcuts()
            MoreDestination.Reminder -> others.reminders()
            MoreDestination.Backup -> others.backup()
            MoreDestination.Cleanup -> others.cleanup()
            MoreDestination.Privacy -> navController.navigateOnce(PrivacyRoute)
            MoreDestination.About -> navController.navigateOnce(AboutRoute)
            MoreDestination.Licenses -> navController.navigateOnce(LicensesRoute)
        }
    }
    composable<MoreRoute> { MoreScreen(onBack = onBack, onOpen = open, hasCrashReport = hasCrashReport()) }
    composable<SettingsRoute> {
        SettingsScreen(onBack = onBack, onOpen = open, fields = settingsFields)
    }
    composable<PrivacyRoute> { PrivacyScreen(onBack = onBack) }
    composable<AboutRoute> { AboutScreen(onBack = onBack) }
    composable<LicensesRoute> { LicensesScreen(onBack = onBack) }
}
