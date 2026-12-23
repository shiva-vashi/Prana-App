package com.shivavashi.prana.feature.backup.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.shivavashi.prana.feature.backup.BackupScreen
import kotlinx.serialization.Serializable

@Serializable
data object BackupRoute

/** The feature's navigation entry point. */
fun NavGraphBuilder.backupSection(onBack: () -> Unit) {
    composable<BackupRoute> { BackupScreen(onBack = onBack) }
}
