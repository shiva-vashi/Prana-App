package com.shivavashi.prana.feature.counter

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.shivavashi.prana.feature.counter.detail.CounterScreen
import com.shivavashi.prana.feature.counter.detail.CounterViewModel
import com.shivavashi.prana.feature.counter.list.CountListScreen
import com.shivavashi.prana.feature.counter.list.CountListViewModel
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The default page: the list of counts. */
@Serializable
data object CountListRoute

/** One count's counter screen. */
@Serializable
data class CounterRoute(val countId: Long)

/**
 * The feature's navigation entry point. The app module calls this inside its
 * NavHost; features never reference each other's routes directly.
 */
fun NavGraphBuilder.counterSection(navController: NavController, onOpenMore: () -> Unit = {}) {
    composable<CountListRoute> {
        CountListHost(onOpenCount = { navController.navigate(CounterRoute(it)) }, onOpenMore = onOpenMore)
    }
    composable<CounterRoute> { entry ->
        val route = entry.toRoute<CounterRoute>()
        CounterHost(countId = route.countId, onBack = { navController.popBackStack() })
    }
}

@Composable
private fun CountListHost(
    onOpenCount: (Long) -> Unit,
    onOpenMore: () -> Unit,
    viewModel: CountListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    CountListScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onOpenCount = onOpenCount,
        onOpenMore = onOpenMore,
    )
}

@Composable
private fun CounterHost(
    countId: Long,
    onBack: () -> Unit,
    viewModel: CounterViewModel = koinViewModel(key = "counter-$countId") { parametersOf(countId) },
) {
    val state by viewModel.state.collectAsState()
    // Leave if the count disappears (e.g. deleted).
    LaunchedEffect(state.isMissing) { if (state.isMissing) onBack() }
    CounterScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack)
}
