package com.shivavashi.prana.feature.sankalpa.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.shivavashi.prana.feature.sankalpa.NewVowScreen
import com.shivavashi.prana.feature.sankalpa.NewVowViewModel
import com.shivavashi.prana.feature.sankalpa.SankalpaIntent
import com.shivavashi.prana.feature.sankalpa.SankalpaScreen
import com.shivavashi.prana.feature.sankalpa.SankalpaViewModel
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/** The user's vows. */
@Serializable
data object SankalpaRoute

/** Making a vow. */
@Serializable
data object NewVowRoute

/** The feature's navigation entry point. [onOpenCount] shows a count's counter, [onOpenGroup] a group's page. */
fun NavGraphBuilder.sankalpaSection(
    onBack: () -> Unit,
    onNewVow: () -> Unit,
    onOpenCount: (Long) -> Unit,
    onOpenGroup: (Long) -> Unit,
) {
    composable<SankalpaRoute> {
        val viewModel: SankalpaViewModel = koinViewModel()
        val state by viewModel.state.collectAsState()
        LifecycleResumeEffect(viewModel) {
            viewModel.onIntent(SankalpaIntent.Shown)
            onPauseOrDispose {}
        }
        SankalpaScreen(state, viewModel::onIntent, onNewVow, onOpenCount, onOpenGroup, onBack)
    }
    composable<NewVowRoute> {
        val viewModel: NewVowViewModel = koinViewModel()
        val state by viewModel.state.collectAsState()
        LaunchedEffect(state.isSaved) { if (state.isSaved) onBack() }
        NewVowScreen(state, viewModel::onIntent, onBack = onBack)
    }
}
