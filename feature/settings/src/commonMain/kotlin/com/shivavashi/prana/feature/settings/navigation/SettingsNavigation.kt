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
import com.shivavashi.prana.feature.settings.backup.BackupScreen
import kotlinx.serialization.Serializable

/** The More page, which leads to all the others. */
@Serializable
data object MoreRoute

@Serializable
data object SettingsRoute

@Serializable
data object BackupRoute

@Serializable
data object PrivacyRoute

@Serializable
data object AboutRoute

@Serializable
data object LicensesRoute

/**
 * The feature's navigation entry point. [settingsFields] are shown on the Settings page.
 * [onEditShortcuts], [onOpenReminders] and [onOpenCrashReport] leave for other features.
 */
fun NavGraphBuilder.settingsSection(
    navController: NavController,
    settingsFields: SettingsFields,
    onEditShortcuts: () -> Unit,
    onOpenReminders: () -> Unit,
    hasCrashReport: @Composable () -> Boolean,
    onOpenCrashReport: () -> Unit,
    onBack: () -> Unit,
) {
    val open: (MoreDestination) -> Unit = { destination ->
        when (destination) {
            MoreDestination.CrashReport -> onOpenCrashReport()
            MoreDestination.Settings -> navController.navigateOnce(SettingsRoute)
            MoreDestination.Shortcuts -> onEditShortcuts()
            MoreDestination.Reminder -> onOpenReminders()
            MoreDestination.Backup -> navController.navigateOnce(BackupRoute)
            MoreDestination.Privacy -> navController.navigateOnce(PrivacyRoute)
            MoreDestination.About -> navController.navigateOnce(AboutRoute)
            MoreDestination.Licenses -> navController.navigateOnce(LicensesRoute)
        }
    }
    composable<MoreRoute> { MoreScreen(onBack = onBack, onOpen = open, hasCrashReport = hasCrashReport()) }
    composable<SettingsRoute> {
        SettingsScreen(onBack = onBack, onOpen = open, fields = settingsFields)
    }
    composable<BackupRoute> { BackupScreen(onBack = onBack) }
    composable<PrivacyRoute> { PrivacyScreen(onBack = onBack) }
    composable<AboutRoute> { AboutScreen(onBack = onBack) }
    composable<LicensesRoute> { LicensesScreen(onBack = onBack) }
}
