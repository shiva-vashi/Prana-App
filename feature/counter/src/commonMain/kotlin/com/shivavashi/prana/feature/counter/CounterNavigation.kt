package com.shivavashi.prana.feature.counter

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/** Type-safe route for the counter screen (Section 6). */
@Serializable
data object CounterRoute

/**
 * The feature's navigation entry point. The app module calls this inside its
 * NavHost; features never reference each other's routes directly.
 */
fun NavGraphBuilder.counterSection() {
    composable<CounterRoute> {
        CounterScreenHost()
    }
}

/** Stateful wrapper: binds the ViewModel (via Koin) to the stateless screen. */
@Composable
fun CounterScreenHost(viewModel: CounterViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsState()
    CounterScreen(state = state, onIntent = viewModel::onIntent)
}
