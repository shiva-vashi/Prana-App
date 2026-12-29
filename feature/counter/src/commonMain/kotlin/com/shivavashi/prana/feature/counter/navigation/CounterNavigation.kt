package com.shivavashi.prana.feature.counter.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.shivavashi.prana.designsystem.navigation.navigateOnce
import com.shivavashi.prana.designsystem.navigation.popBackStackSafely
import com.shivavashi.prana.feature.counter.deleted.DeletedCountsScreen
import com.shivavashi.prana.feature.counter.deleted.DeletedCountsViewModel
import com.shivavashi.prana.feature.counter.detail.CountGroupsViewModel
import com.shivavashi.prana.feature.counter.detail.CounterIntent
import com.shivavashi.prana.feature.counter.detail.CounterScreen
import com.shivavashi.prana.feature.counter.detail.CounterViewModel
import com.shivavashi.prana.feature.counter.groups.IncomingGroupLinks
import com.shivavashi.prana.feature.counter.insights.AllInsightsScreen
import com.shivavashi.prana.feature.counter.insights.AllInsightsViewModel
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

/** The insights of all counts together. */
@Serializable
data object AllInsightsRoute

/** The deleted counts, which can be brought back. */
@Serializable
data object DeletedCountsRoute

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
            onOpenCount = { navController.navigateOnce(CounterRoute(it)) },
            onOpenMore = onOpenMore,
            onBack = onBackFromList,
            onOpenInsights = navController.openInsights(),
            onOpenGroup = { navController.navigateOnce(GroupRoute(it)) },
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
            onOpenCount = { navController.navigateOnce(CounterRoute(it)) },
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
            onOpenInsights = { navController.navigateOnce(CountInsightsRoute(route.countId)) },
        )
    }
    composable<CountInsightsRoute> { entry ->
        val route = entry.toRoute<CountInsightsRoute>()
        CountInsightsHost(countId = route.countId, onBack = { navController.popBackStackSafely() })
    }
    composable<AllInsightsRoute> {
        val viewModel: AllInsightsViewModel = koinViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        AllInsightsScreen(
            state = state,
            onOpenDeleted = { navController.navigateOnce(DeletedCountsRoute) },
            onBack = { navController.popBackStackSafely() },
        )
    }
    composable<DeletedCountsRoute> {
        val viewModel: DeletedCountsViewModel = koinViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        DeletedCountsScreen(state, viewModel::onIntent, onBack = { navController.popBackStackSafely() })
    }
}

fun NavController.openInsights() = OpenInsights(
    group = { navigateOnce(GroupInsightsRoute(it)) },
    count = { navigateOnce(CountInsightsRoute(it)) },
    all = { navigateOnce(AllInsightsRoute) },
)

@Composable
fun CountListHost(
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
fun GroupInsightsHost(
    groupId: Long,
    onBack: () -> Unit,
    viewModel: GroupInsightsViewModel = koinViewModel(key = "insights-$groupId") { parametersOf(groupId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.isMissing) { if (state.isMissing) onBack() }
    GroupInsightsScreen(state = state, onBack = onBack)
}

/** Connects the counter and the count's groups, two ViewModels, to one page. */
@Composable
internal fun CounterHost(
    countId: Long,
    onBack: () -> Unit,
    onOpenInsights: () -> Unit,
    viewModel: CounterViewModel = koinViewModel(key = "counter-$countId") { parametersOf(countId) },
    groupsViewModel: CountGroupsViewModel =
        koinViewModel(key = "count-groups-$countId") { parametersOf(countId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val groupsState by groupsViewModel.state.collectAsStateWithLifecycle()
    // After unlocking the phone, a black screen without buttons would confuse.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onIntent(CounterIntent.CloseEyesClosed) }
    // Leave if the count disappears (e.g. deleted).
    LaunchedEffect(state.isMissing) { if (state.isMissing) onBack() }
    CounterScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onBack = onBack,
        onOpenInsights = onOpenInsights,
        groupsState = groupsState,
        onGroupsIntent = groupsViewModel::onIntent,
    )
}

@Composable
fun CountInsightsHost(
    countId: Long,
    onBack: () -> Unit,
    viewModel: CountInsightsViewModel = koinViewModel(key = "count-insights-$countId") { parametersOf(countId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.isMissing) { if (state.isMissing) onBack() }
    CountInsightsScreen(state = state, onBack = onBack)
}
