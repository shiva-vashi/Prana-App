package com.shivavashi.prana.feature.lotus.navigation

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.shivavashi.prana.feature.lotus.LotusIntent
import com.shivavashi.prana.feature.lotus.LotusScreen
import com.shivavashi.prana.feature.lotus.LotusViewModel
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/** The lotus that grows with japa. */
@Serializable
data object LotusRoute

/** The feature's navigation entry point. */
fun NavGraphBuilder.lotusSection(onBack: () -> Unit) {
    composable<LotusRoute> {
        val viewModel: LotusViewModel = koinViewModel()
        val state by viewModel.state.collectAsState()
        LifecycleResumeEffect(viewModel) {
            viewModel.onIntent(LotusIntent.Shown)
            onPauseOrDispose {}
        }
        LotusScreen(state, viewModel::onIntent, onBack)
    }
}
