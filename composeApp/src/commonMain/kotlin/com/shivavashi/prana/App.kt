package com.shivavashi.prana

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.feature.counter.common.AppTapFeedback
import com.shivavashi.prana.feature.silence.SilenceKeeper
import com.shivavashi.prana.model.ThemeMode
import org.koin.compose.koinInject

/**
 * Root composable, shared across every platform target. Themes the app and
 * hands off to the navigation host.
 */
@Composable
fun App(onDarkThemeChange: (Boolean) -> Unit = {}) {
    val observeSettings = koinInject<ObserveCounterSettingsUseCase>()
    val settings by remember { observeSettings() }.collectAsStateWithLifecycle(initialValue = null)
    val dark = when (settings?.theme ?: ThemeMode.SYSTEM) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    LaunchedEffect(dark) { onDarkThemeChange(dark) }
    // Here and not on the silence page, so the bell rings on whatever page the user is.
    val silence = koinInject<SilenceKeeper>()
    LaunchedEffect(silence) { silence.run() }
    // Once for all pages: "days left" is right when the user returns, and when a page is open at midnight.
    val currentDay = koinInject<CurrentDay>()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, currentDay) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { currentDay.follow() }
    }
    // The global Click sound and Haptics settings decide tap feedback app-wide.
    AppTapFeedback(sound = settings?.sound ?: false, haptics = settings?.haptics ?: false) {
        PranaTheme(darkTheme = dark) {
            // Paint the window background so no light flash shows between screens in night mode.
            Surface(color = MaterialTheme.colorScheme.background) { AppNavHost() }
        }
    }
}
