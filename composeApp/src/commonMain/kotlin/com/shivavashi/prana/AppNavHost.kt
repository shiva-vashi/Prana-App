package com.shivavashi.prana

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.shivavashi.prana.feature.breath.navigation.BreathRoute
import com.shivavashi.prana.feature.breath.navigation.breathSection
import com.shivavashi.prana.feature.counter.backup.BackupScreen
import com.shivavashi.prana.feature.counter.groups.IncomingGroupLinks
import com.shivavashi.prana.feature.counter.more.AboutScreen
import com.shivavashi.prana.feature.counter.more.LicensesScreen
import com.shivavashi.prana.feature.counter.more.MoreDestination
import com.shivavashi.prana.feature.counter.more.MoreScreen
import com.shivavashi.prana.feature.counter.more.PrivacyScreen
import com.shivavashi.prana.feature.counter.more.SettingsScreen
import com.shivavashi.prana.feature.counter.navigation.CountListRoute
import com.shivavashi.prana.feature.counter.navigation.counterSection
import com.shivavashi.prana.feature.counter.navigation.popBackStackSafely
import com.shivavashi.prana.feature.counter.reminder.ReminderScreen
import com.shivavashi.prana.feature.lotus.navigation.LotusRoute
import com.shivavashi.prana.feature.lotus.navigation.lotusSection
import com.shivavashi.prana.feature.sankalpa.navigation.NewVowRoute
import com.shivavashi.prana.feature.sankalpa.navigation.SankalpaRoute
import com.shivavashi.prana.feature.sankalpa.navigation.sankalpaSection
import com.shivavashi.prana.feature.silence.navigation.SilenceRoute
import com.shivavashi.prana.feature.silence.navigation.silenceSection
import com.shivavashi.prana.feature.widget.GitaWidgetController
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
import org.koin.mp.KoinPlatform

/** The master page: a tile per section of the app. */
@Serializable
data object HomeRoute

@Serializable
data object MoreRoute

@Serializable
data object SettingsRoute

@Serializable
data object ReminderRoute

@Serializable
data object BackupRoute

@Serializable
data object PrivacyRoute

@Serializable
data object AboutRoute

@Serializable
data object LicensesRoute

/**
 * The single NavHost (Section 6). Each feature contributes its own graph via a
 * NavGraphBuilder extension; the app wires them together and owns navigation.
 * The app opens on [HomeRoute], whose tiles lead to each section.
 */
@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    // Only platforms with a home-screen widget bind a controller (Android today).
    val hasWidget = remember { KoinPlatform.getKoin().getOrNull<GitaWidgetController>() != null }
    val back: () -> Unit = { navController.popBackStackSafely() }

    // A tapped group link is imported by the Japa list, so take the user there.
    val link by IncomingGroupLinks.pending.collectAsStateWithLifecycle()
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
        moreSection(navController, hasWidget)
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

/** App-level pages: More, Settings, Reminders, Back up and restore, Privacy policy, About, Licences. */
private fun NavGraphBuilder.moreSection(navController: NavController, hasWidget: Boolean) {
    val back: () -> Unit = { navController.popBackStackSafely() }
    composable<MoreRoute> {
        MoreScreen(onBack = back, onOpen = navController::open)
    }
    composable<SettingsRoute> {
        SettingsScreen(onBack = back, hasWidget = hasWidget, onOpen = navController::open)
    }
    composable<ReminderRoute> { ReminderScreen(onBack = back) }
    composable<BackupRoute> { BackupScreen(onBack = back) }
    composable<PrivacyRoute> { PrivacyScreen(onBack = back) }
    composable<AboutRoute> { AboutScreen(onBack = back) }
    composable<LicensesRoute> { LicensesScreen(onBack = back) }
}

private fun NavController.open(destination: MoreDestination) = when (destination) {
    MoreDestination.Settings -> navigate(SettingsRoute)
    MoreDestination.Reminder -> navigate(ReminderRoute)
    MoreDestination.Widget -> navigate(WidgetSettingsRoute)
    MoreDestination.Backup -> navigate(BackupRoute)
    MoreDestination.Privacy -> navigate(PrivacyRoute)
    MoreDestination.About -> navigate(AboutRoute)
    MoreDestination.Licenses -> navigate(LicensesRoute)
}
