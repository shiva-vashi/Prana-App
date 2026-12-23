package com.shivavashi.prana.feature.crash.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.shivavashi.prana.feature.crash.CrashReportScreen
import kotlinx.serialization.Serializable

@Serializable
data object CrashReportRoute

/** The feature's navigation entry point. Reports are sent to [supportEmail]. */
fun NavGraphBuilder.crashSection(supportEmail: String, onBack: () -> Unit) {
    composable<CrashReportRoute> { CrashReportScreen(supportEmail, onBack = onBack) }
}
