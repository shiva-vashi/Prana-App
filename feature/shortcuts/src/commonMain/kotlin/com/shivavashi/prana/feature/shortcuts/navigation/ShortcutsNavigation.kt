package com.shivavashi.prana.feature.shortcuts.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.shivavashi.prana.feature.shortcuts.EditShortcutsScreen
import com.shivavashi.prana.feature.shortcuts.ShortcutsViewModel
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/** Choosing the shortcuts on Home. */
@Serializable
data object EditShortcutsRoute

/** The feature's navigation entry point. */
fun NavGraphBuilder.shortcutsSection(onBack: () -> Unit) {
    composable<EditShortcutsRoute> {
        val viewModel: ShortcutsViewModel = koinViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        EditShortcutsScreen(state, viewModel::onIntent, onBack)
    }
}
