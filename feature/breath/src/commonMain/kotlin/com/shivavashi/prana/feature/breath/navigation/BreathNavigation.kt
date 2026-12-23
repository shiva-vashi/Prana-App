package com.shivavashi.prana.feature.breath.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.shivavashi.prana.feature.breath.BreathIntent
import com.shivavashi.prana.feature.breath.BreathScreen
import com.shivavashi.prana.feature.breath.BreathViewModel
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/**
 * The breath and Om timer. [pattern] is the name of the rhythm to choose at first, or null for the last one. The
 * ViewModel reads it from its `SavedStateHandle`.
 */
@Serializable
data class BreathRoute(val pattern: String? = null)

/** The feature's navigation entry point. */
fun NavGraphBuilder.breathSection(onBack: () -> Unit) {
    composable<BreathRoute> {
        val viewModel: BreathViewModel = koinViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        // Nobody follows a circle they can't see, and a hidden app shouldn't vibrate.
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onIntent(BreathIntent.Pause) }
        BreathScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack)
    }
}
