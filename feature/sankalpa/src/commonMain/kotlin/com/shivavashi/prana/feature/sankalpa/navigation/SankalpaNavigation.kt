package com.shivavashi.prana.feature.sankalpa.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.shivavashi.prana.feature.sankalpa.NewVowScreen
import com.shivavashi.prana.feature.sankalpa.NewVowViewModel
import com.shivavashi.prana.feature.sankalpa.SankalpaIntent
import com.shivavashi.prana.feature.sankalpa.SankalpaScreen
import com.shivavashi.prana.feature.sankalpa.SankalpaViewModel
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/** Today's actions, or the vow with [vowId] opened; 0 is none. */
@Serializable
data class SankalpaRoute(val vowId: Long = 0)

/** Making a vow. */
@Serializable
data object NewVowRoute

/** Editing the vow with [vowId]. The ViewModel reads it from its `SavedStateHandle`. */
@Serializable
data class EditVowRoute(val vowId: Long)

/** The feature's navigation entry point. */
fun NavGraphBuilder.sankalpaSection(onBack: () -> Unit, onNewVow: () -> Unit, onEditVow: (Long) -> Unit) {
    composable<SankalpaRoute> { entry ->
        val viewModel: SankalpaViewModel = koinViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        LifecycleResumeEffect(viewModel) {
            viewModel.onIntent(SankalpaIntent.Shown)
            onPauseOrDispose {}
        }
        SankalpaScreen(
            state,
            viewModel::onIntent,
            onNewVow,
            onBack,
            shownVowId = entry.toRoute<SankalpaRoute>().vowId,
            onEditVow = onEditVow,
        )
    }
    composable<NewVowRoute> { VowForm(onBack) }
    composable<EditVowRoute> { VowForm(onBack) }
}

@Composable
fun VowForm(onBack: () -> Unit) {
    val viewModel: NewVowViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val today by viewModel.today.collectAsStateWithLifecycle()
    LaunchedEffect(state.isSaved) { if (state.isSaved) onBack() }
    NewVowScreen(state, viewModel::onIntent, onBack = onBack, today = today)
}
