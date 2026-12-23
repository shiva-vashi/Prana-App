package com.shivavashi.prana

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.shivavashi.prana.feature.breath.navigation.BreathRoute
import com.shivavashi.prana.feature.breath.navigation.breathSection
import com.shivavashi.prana.feature.counter.common.GlobalSettingsFields
import com.shivavashi.prana.feature.counter.groups.IncomingGroupLinks
import com.shivavashi.prana.feature.counter.navigation.CountListRoute
import com.shivavashi.prana.feature.counter.navigation.counterSection
import com.shivavashi.prana.feature.counter.navigation.popBackStackSafely
import com.shivavashi.prana.feature.lotus.navigation.LotusRoute
import com.shivavashi.prana.feature.lotus.navigation.lotusSection
import com.shivavashi.prana.feature.reminder.navigation.ReminderRoute
import com.shivavashi.prana.feature.reminder.navigation.reminderSection
import com.shivavashi.prana.feature.sankalpa.navigation.NewVowRoute
import com.shivavashi.prana.feature.sankalpa.navigation.SankalpaRoute
import com.shivavashi.prana.feature.sankalpa.navigation.sankalpaSection
import com.shivavashi.prana.feature.settings.navigation.MoreRoute
import com.shivavashi.prana.feature.settings.navigation.settingsSection
import com.shivavashi.prana.feature.silence.navigation.SilenceRoute
import com.shivavashi.prana.feature.silence.navigation.silenceSection
import com.shivavashi.prana.feature.widget.GitaWidgetSupport
import com.shivavashi.prana.feature.widget.navigation.WidgetSettingsRoute
import com.shivavashi.prana.feature.widget.navigation.widgetSection
import com.shivavashi.prana.generated.resources.Res
import com.shivavashi.prana.generated.resources.home_breath
import com.shivavashi.prana.generated.resources.home_breath_sub
import com.shivavashi.prana.generated.resources.home_japa
import com.shivavashi.prana.generated.resources.home_japa_sub
import com.shivavashi.prana.generated.resources.home_lotus
import com.shivavashi.prana.generated.resources.home_lotus_sub
import com.shivavashi.prana.generated.resources.home_more
import com.shivavashi.prana.generated.resources.home_more_sub
import com.shivavashi.prana.generated.resources.home_sankalpa
import com.shivavashi.prana.generated.resources.home_sankalpa_sub
import com.shivavashi.prana.generated.resources.home_silence
import com.shivavashi.prana.generated.resources.home_silence_sub
import com.shivavashi.prana.generated.resources.home_widget
import com.shivavashi.prana.generated.resources.home_widget_sub
import com.shivavashi.prana.home.HomeScreen
import com.shivavashi.prana.home.HomeTile
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

/** The master page: a tile per section of the app. */
@Serializable
data object HomeRoute

/**
 * The single NavHost. Each feature contributes its own graph via a
 * NavGraphBuilder extension; the app wires them together and owns navigation.
 * The app opens on [HomeRoute], whose tiles lead to each section.
 */
@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val hasWidget = koinInject<GitaWidgetSupport>().isAvailable
    val back: () -> Unit = { navController.popBackStackSafely() }

    // A tapped group link is imported by the Japa list, so take the user there.
    val link by koinInject<IncomingGroupLinks>().pending.collectAsStateWithLifecycle()
    LaunchedEffect(link) {
        if (link != null) navController.navigate(CountListRoute) { launchSingleTop = true }
    }

    NavHost(
        navController = navController,
        startDestination = HomeRoute,
    ) {
        composable<HomeRoute> {
            HomeScreen(tiles = homeTiles(navController, hasWidget))
        }
        counterSection(navController, onOpenMore = { navController.navigate(MoreRoute) }, onBackFromList = back)
        sankalpaSection(onBack = back, onNewVow = { navController.navigate(NewVowRoute) })
        breathSection(onBack = back)
        lotusSection(navController, onBack = back)
        silenceSection(navController, onBack = back)
        if (hasWidget) widgetSection(onBack = back)
        reminderSection(onBack = back)
        settingsSection(
            navController = navController,
            settingsFields = { settings, onChange -> GlobalSettingsFields(settings, onChange = onChange) },
            onOpenReminders = { navController.navigate(ReminderRoute) },
            onOpenWidget = { navController.navigate(WidgetSettingsRoute) }.takeIf { hasWidget },
            onBack = back,
        )
    }
}

/** Home's tiles, in order. New sections add a tile here. */
private fun homeTiles(navController: NavController, hasWidget: Boolean): List<HomeTile> = buildList {
    add(
        HomeTile("japa", "📿", Res.string.home_japa, Res.string.home_japa_sub) {
            navController.navigate(CountListRoute)
        },
    )
    add(
        HomeTile("sankalpa", "🙏", Res.string.home_sankalpa, Res.string.home_sankalpa_sub) {
            navController.navigate(SankalpaRoute)
        },
    )
    add(
        HomeTile("breath", "🌬️", Res.string.home_breath, Res.string.home_breath_sub) {
            navController.navigate(BreathRoute)
        },
    )
    add(
        HomeTile("silence", "🤫", Res.string.home_silence, Res.string.home_silence_sub) {
            navController.navigate(SilenceRoute)
        },
    )
    add(
        HomeTile("lotus", "🌸", Res.string.home_lotus, Res.string.home_lotus_sub) {
            navController.navigate(LotusRoute)
        },
    )
    if (hasWidget) {
        add(
            HomeTile("widget", "🪷", Res.string.home_widget, Res.string.home_widget_sub) {
                navController.navigate(WidgetSettingsRoute)
            },
        )
    }
    add(HomeTile("more", "≡", Res.string.home_more, Res.string.home_more_sub) { navController.navigate(MoreRoute) })
}
