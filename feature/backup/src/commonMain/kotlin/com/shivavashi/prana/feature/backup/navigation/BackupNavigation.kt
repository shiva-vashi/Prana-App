package com.shivavashi.prana.feature.backup.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.shivavashi.prana.designsystem.navigation.navigateOnce
import com.shivavashi.prana.feature.backup.BackupScreen
import com.shivavashi.prana.feature.backup.cleanup.CleanupScreen
import kotlinx.serialization.Serializable

@Serializable
data object BackupRoute

@Serializable
data object CleanupRoute

/** The feature's navigation entry point. */
fun NavGraphBuilder.backupSection(navController: NavController, onBack: () -> Unit) {
    composable<BackupRoute> { BackupScreen(onBack = onBack) }
    composable<CleanupRoute> {
        CleanupScreen(onBackUp = { navController.navigateOnce(BackupRoute) }, onBack = onBack)
    }
}
