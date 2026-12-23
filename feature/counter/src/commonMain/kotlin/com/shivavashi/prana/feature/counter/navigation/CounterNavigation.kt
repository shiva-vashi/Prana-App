package com.shivavashi.prana.feature.counter.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.shivavashi.prana.feature.counter.detail.CounterScreen
import com.shivavashi.prana.feature.counter.detail.CounterViewModel
import com.shivavashi.prana.feature.counter.groups.IncomingGroupLinks
import com.shivavashi.prana.feature.counter.insights.CountInsightsScreen
import com.shivavashi.prana.feature.counter.insights.CountInsightsViewModel
import com.shivavashi.prana.feature.counter.insights.GroupInsightsScreen
import com.shivavashi.prana.feature.counter.insights.GroupInsightsViewModel
import com.shivavashi.prana.feature.counter.list.CountListIntent
import com.shivavashi.prana.feature.counter.list.CountListScreen
import com.shivavashi.prana.feature.counter.list.CountListViewModel
import com.shivavashi.prana.feature.counter.list.GroupScreen
import com.shivavashi.prana.feature.counter.list.GroupViewModel
import com.shivavashi.prana.feature.counter.list.OpenInsights
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The Japa page: the list of counts and groups. */
@Serializable
data object CountListRoute

/** One count's counter screen. */
@Serializable
data class CounterRoute(val countId: Long)

/** One group's page: its counts as Active and Completed. */
@Serializable
data class GroupRoute(val groupId: Long)

/** One group's insights (charts). */
@Serializable
data class GroupInsightsRoute(val groupId: Long)

/** One count's insights (streaks and chart). */
@Serializable
data class CountInsightsRoute(val countId: Long)

/**
 * Goes back one page, but never pops the start page: popping it leaves the
 * NavHost empty and the app shows a blank white screen (e.g. a double tap on
 * a back arrow, or a back tap racing a "count deleted" auto-back).
 */
fun NavController.popBackStackSafely() {
    if (previousBackStackEntry != null) popBackStack()
}

/**
 * The feature's navigation entry point. The app module calls this inside its
 * NavHost; features never reference each other's routes directly.
 * [onBackFromList], when given, puts a back arrow on the Japa list.
 */
fun NavGraphBuilder.counterSection(
    navController: NavController,
    onOpenMore: () -> Unit = {},
    onBackFromList: (() -> Unit)? = null,
) {
    composable<CountListRoute> {
        CountListHost(
            onOpenCount = { navController.navigate(CounterRoute(it)) },
            onOpenMore = onOpenMore,
            onBack = onBackFromList,
            onOpenInsights = navController.openInsights(),
            onOpenGroup = { navController.navigate(GroupRoute(it)) },
        )
    }
    composable<GroupRoute> { entry ->
        val route = entry.toRoute<GroupRoute>()
        val viewModel: GroupViewModel =
            koinViewModel(key = "group-${route.groupId}") { parametersOf(route.groupId) }
        val state by viewModel.state.collectAsStateWithLifecycle()
        GroupScreen(
            state = state,
            onIntent = viewModel::onIntent,
            onOpenCount = { navController.navigate(CounterRoute(it)) },
            onOpenInsights = navController.openInsights(),
            onBack = { navController.popBackStackSafely() },
        )
    }
    composable<GroupInsightsRoute> { entry ->
        val route = entry.toRoute<GroupInsightsRoute>()
        GroupInsightsHost(groupId = route.groupId, onBack = { navController.popBackStackSafely() })
    }
    composable<CounterRoute> { entry ->
        val route = entry.toRoute<CounterRoute>()
        CounterHost(
            countId = route.countId,
            onBack = { navController.popBackStackSafely() },
            onOpenInsights = { navController.navigate(CountInsightsRoute(route.countId)) },
        )
    }
    composable<CountInsightsRoute> { entry ->
        val route = entry.toRoute<CountInsightsRoute>()
        CountInsightsHost(countId = route.countId, onBack = { navController.popBackStackSafely() })
    }
}

private fun NavController.openInsights() = OpenInsights(
    group = { navigate(GroupInsightsRoute(it)) },
    count = { navigate(CountInsightsRoute(it)) },
)

@Composable
private fun CountListHost(
    onOpenCount: (Long) -> Unit,
    onOpenMore: () -> Unit,
    onOpenInsights: OpenInsights,
    onOpenGroup: (Long) -> Unit,
    onBack: (() -> Unit)?,
    viewModel: CountListViewModel = koinViewModel(),
    links: IncomingGroupLinks = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // A tapped group link (the app was opened with it) is answered here.
    val link by links.pending.collectAsStateWithLifecycle()
    LaunchedEffect(link) {
        val text = link ?: return@LaunchedEffect
        links.consume()
        viewModel.onIntent(CountListIntent.OpenGroupLink(text))
    }
    CountListScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onOpenCount = onOpenCount,
        onOpenMore = onOpenMore,
        onOpenInsights = onOpenInsights,
        onOpenGroup = onOpenGroup,
        onBack = onBack,
    )
}

@Composable
private fun GroupInsightsHost(
    groupId: Long,
    onBack: () -> Unit,
    viewModel: GroupInsightsViewModel = koinViewModel(key = "insights-$groupId") { parametersOf(groupId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.isMissing) { if (state.isMissing) onBack() }
    GroupInsightsScreen(state = state, onBack = onBack)
}

@Composable
private fun CounterHost(
    countId: Long,
    onBack: () -> Unit,
    onOpenInsights: () -> Unit,
    viewModel: CounterViewModel = koinViewModel(key = "counter-$countId") { parametersOf(countId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Leave if the count disappears (e.g. deleted).
    LaunchedEffect(state.isMissing) { if (state.isMissing) onBack() }
    CounterScreen(state = state, onIntent = viewModel::onIntent, onBack = onBack, onOpenInsights = onOpenInsights)
}

@Composable
private fun CountInsightsHost(
    countId: Long,
    onBack: () -> Unit,
    viewModel: CountInsightsViewModel = koinViewModel(key = "count-insights-$countId") { parametersOf(countId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.isMissing) { if (state.isMissing) onBack() }
    CountInsightsScreen(state = state, onBack = onBack)
}
