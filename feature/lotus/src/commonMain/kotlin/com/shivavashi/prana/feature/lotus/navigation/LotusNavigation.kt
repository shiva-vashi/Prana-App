package com.shivavashi.prana.feature.lotus.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.shivavashi.prana.designsystem.navigation.navigateOnce
import com.shivavashi.prana.feature.lotus.LotusIntent
import com.shivavashi.prana.feature.lotus.LotusViewModel
import com.shivavashi.prana.feature.lotus.PondScreen
import com.shivavashi.prana.feature.lotus.SummaryScreen
import com.shivavashi.prana.model.PondSection
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/** The pond that grows with japa. */
@Serializable
data object LotusRoute

/** The pond in numbers. */
@Serializable
data object LotusSummaryRoute

/** The feature's navigation entry point. */
fun NavGraphBuilder.lotusSection(navController: NavController, onBack: () -> Unit) {
    composable<LotusRoute> { entry ->
        val viewModel = shownViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val open by entry.savedStateHandle.getStateFlow<String?>(OPEN_SECTION, null).collectAsStateWithLifecycle()
        PondScreen(
            state = state,
            onIntent = viewModel::onIntent,
            onSummary = { navController.navigateOnce(LotusSummaryRoute) },
            onBack = onBack,
            open = open?.let(PondSection::valueOf),
            onOpened = { entry.savedStateHandle[OPEN_SECTION] = null },
        )
    }
    composable<LotusSummaryRoute> {
        val viewModel = shownViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        SummaryScreen(
            state = state,
            onIntent = viewModel::onIntent,
            onOpenSection = {
                navController.openPondAt(it, onBack)
            },
            onBack = onBack,
        )
    }
}

/** Leaves the summary for the pond, at [section]. A shortcut opens the summary without the pond behind it. */
private fun NavController.openPondAt(section: PondSection, onBack: () -> Unit) {
    val behind = previousBackStackEntry
    if (behind?.destination?.hasRoute<LotusRoute>() == true) {
        behind.savedStateHandle[OPEN_SECTION] = section.name
        onBack()
    } else {
        navigate(LotusRoute) {
            popUpTo<LotusSummaryRoute> { inclusive = true }
            launchSingleTop = true
        }
        currentBackStackEntry?.savedStateHandle?.set(OPEN_SECTION, section.name)
    }
}

@Composable
private fun shownViewModel(): LotusViewModel {
    val viewModel: LotusViewModel = koinViewModel()
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(LotusIntent.Shown)
        onPauseOrDispose {}
    }
    return viewModel
}

/** What the summary leaves for the pond: the section that was tapped. */
private const val OPEN_SECTION = "openSection"
