package com.shivavashi.prana.feature.breath.navigation

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.shivavashi.prana.feature.breath.BreathIntent
import com.shivavashi.prana.feature.breath.BreathScreen
import com.shivavashi.prana.feature.breath.BreathViewModel
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/** The breath and Om timer. */
@Serializable
data object BreathRoute

/** The feature's navigation entry point. */
fun NavGraphBuilder.breathSection(onBack: () -> Unit) {
    composable<BreathRoute> {
        val viewModel: BreathViewModel = koinViewModel()
        val state by viewModel.state.collectAsState()
        // Nobody follows a circle they can't see, and a hidden app shouldn't vibrate.
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onIntent(BreathIntent.Pause) }
        BreathScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack)
    }
}
