package com.shivavashi.prana.feature.silence.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.shivavashi.prana.designsystem.device.rememberNotificationPermission
import com.shivavashi.prana.feature.silence.SilenceActions
import com.shivavashi.prana.feature.silence.SilenceInsightsIntent
import com.shivavashi.prana.feature.silence.SilenceInsightsScreen
import com.shivavashi.prana.feature.silence.SilenceInsightsViewModel
import com.shivavashi.prana.feature.silence.SilenceIntent
import com.shivavashi.prana.feature.silence.SilenceScreen
import com.shivavashi.prana.feature.silence.SilenceViewModel
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/** A timed silence and its form. */
@Serializable
data object SilenceRoute

/** The graph and the past sittings. */
@Serializable
data object SilenceInsightsRoute

/** The feature's navigation entry point. */
fun NavGraphBuilder.silenceSection(navController: NavController, onBack: () -> Unit) {
    composable<SilenceRoute> {
        val viewModel: SilenceViewModel = koinViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        LifecycleResumeEffect(viewModel) {
            viewModel.onIntent(SilenceIntent.Shown)
            onPauseOrDispose {}
        }
        // Whatever the answer is: with the app open, the bell rings without the permission too.
        val permission = rememberNotificationPermission { viewModel.onIntent(SilenceIntent.Start) }
        SilenceScreen(
            state = state,
            onIntent = viewModel::onIntent,
            actions = SilenceActions(
                onStart = { if (state.isAllowed) viewModel.onIntent(SilenceIntent.Start) else permission.request() },
                onOpenNotificationSettings = permission::openSettings,
                onInsights = { navController.navigate(SilenceInsightsRoute) { launchSingleTop = true } },
                onBack = onBack,
            ),
        )
    }
    composable<SilenceInsightsRoute> {
        val viewModel: SilenceInsightsViewModel = koinViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        LifecycleResumeEffect(viewModel) {
            viewModel.onIntent(SilenceInsightsIntent.Shown)
            onPauseOrDispose {}
        }
        SilenceInsightsScreen(state, viewModel::onIntent, onBack)
    }
}
