package com.shivavashi.prana.feature.reminder.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.shivavashi.prana.feature.reminder.ReminderScreen
import kotlinx.serialization.Serializable

/** The Reminders page. */
@Serializable
data object ReminderRoute

/** The feature's navigation entry point. */
fun NavGraphBuilder.reminderSection(onBack: () -> Unit) {
    composable<ReminderRoute> { ReminderScreen(onBack = onBack) }
}
