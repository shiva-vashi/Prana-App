package com.shivavashi.prana.feature.widget.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.shivavashi.prana.feature.widget.WidgetSettingsScreen
import com.shivavashi.prana.feature.widget.WidgetSettingsViewModel
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/** The Gita widget page. */
@Serializable
data object WidgetSettingsRoute

/**
 * The feature's navigation entry point. The app adds it only when the platform
 * binds a [com.shivavashi.prana.feature.widget.GitaWidgetController].
 */
fun NavGraphBuilder.widgetSection(onBack: () -> Unit) {
    composable<WidgetSettingsRoute> {
        val viewModel: WidgetSettingsViewModel = koinViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        WidgetSettingsScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack)
    }
}
