package com.shivavashi.prana

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.shivavashi.prana.designsystem.TileIcons
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.designsystem.navigation.navigateOnce
import com.shivavashi.prana.designsystem.navigation.popBackStackSafely
import com.shivavashi.prana.feature.backup.navigation.BackupRoute
import com.shivavashi.prana.feature.backup.navigation.CleanupRoute
import com.shivavashi.prana.feature.backup.navigation.backupSection
import com.shivavashi.prana.feature.breath.navigation.BreathRoute
import com.shivavashi.prana.feature.breath.navigation.breathSection
import com.shivavashi.prana.feature.counter.common.GlobalSettingsFields
import com.shivavashi.prana.feature.counter.groups.IncomingGroupLinks
import com.shivavashi.prana.feature.counter.navigation.CountListRoute
import com.shivavashi.prana.feature.counter.navigation.counterSection
import com.shivavashi.prana.feature.crash.CrashReportQuestion
import com.shivavashi.prana.feature.crash.hasCrashReport
import com.shivavashi.prana.feature.crash.navigation.CrashReportRoute
import com.shivavashi.prana.feature.crash.navigation.crashSection
import com.shivavashi.prana.feature.lotus.navigation.LotusRoute
import com.shivavashi.prana.feature.lotus.navigation.lotusSection
import com.shivavashi.prana.feature.reminder.navigation.ReminderRoute
import com.shivavashi.prana.feature.reminder.navigation.reminderSection
import com.shivavashi.prana.feature.sankalpa.navigation.EditVowRoute
import com.shivavashi.prana.feature.sankalpa.navigation.NewVowRoute
import com.shivavashi.prana.feature.sankalpa.navigation.SankalpaRoute
import com.shivavashi.prana.feature.sankalpa.navigation.sankalpaSection
import com.shivavashi.prana.feature.settings.AppInfo
import com.shivavashi.prana.feature.settings.navigation.MoreRoute
import com.shivavashi.prana.feature.settings.navigation.OpenOtherPages
import com.shivavashi.prana.feature.settings.navigation.settingsSection
import com.shivavashi.prana.feature.shortcuts.ChosenShortcuts
import com.shivavashi.prana.feature.shortcuts.HomeShortcuts
import com.shivavashi.prana.feature.shortcuts.navigation.EditShortcutsRoute
import com.shivavashi.prana.feature.shortcuts.navigation.shortcutsSection
import com.shivavashi.prana.feature.silence.navigation.SilenceRoute
import com.shivavashi.prana.feature.silence.navigation.silenceSection
import com.shivavashi.prana.feature.widget.HomeShortcut
import com.shivavashi.prana.feature.widget.IncomingShortcuts
import com.shivavashi.prana.feature.widget.Shortcut
import com.shivavashi.prana.generated.resources.Res
import com.shivavashi.prana.generated.resources.home_breath
import com.shivavashi.prana.generated.resources.home_breath_sub
import com.shivavashi.prana.generated.resources.home_japa
import com.shivavashi.prana.generated.resources.home_japa_sub
import com.shivavashi.prana.generated.resources.home_japa_today
import com.shivavashi.prana.generated.resources.home_japa_today_malas
import com.shivavashi.prana.generated.resources.home_lotus
import com.shivavashi.prana.generated.resources.home_lotus_sub
import com.shivavashi.prana.generated.resources.home_more
import com.shivavashi.prana.generated.resources.home_more_sub
import com.shivavashi.prana.generated.resources.home_sankalpa
import com.shivavashi.prana.generated.resources.home_sankalpa_done
import com.shivavashi.prana.generated.resources.home_sankalpa_left
import com.shivavashi.prana.generated.resources.home_sankalpa_sub
import com.shivavashi.prana.generated.resources.home_silence
import com.shivavashi.prana.generated.resources.home_silence_sub
import com.shivavashi.prana.home.HomeScreen
import com.shivavashi.prana.home.HomeTile
import com.shivavashi.prana.home.HomeViewModel
import com.shivavashi.prana.model.MALA_BEADS
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** The master page: a tile per section of the app. */
@Serializable
data object HomeRoute

/**
 * The single NavHost. Each feature contributes its own graph via a
 * NavGraphBuilder extension; the app wires them together and owns navigation.
 * The app opens on [HomeRoute], whose tiles lead to each section.
 */
@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    val back: () -> Unit = { navController.popBackStackSafely() }

    // A tapped group link is imported by the Japa list, so take the user there.
    val link by koinInject<IncomingGroupLinks>().pending.collectAsStateWithLifecycle()
    LaunchedEffect(link) {
        if (link != null) navController.navigateOnce(CountListRoute)
    }

    // A tapped widget button.
    val shortcuts = koinInject<IncomingShortcuts>()
    val shortcut by shortcuts.pending.collectAsStateWithLifecycle()
    val homeShortcuts = koinInject<ChosenShortcuts>()
    LaunchedEffect(shortcut) {
        val asked = shortcut ?: return@LaunchedEffect
        when (asked) {
            is Shortcut -> navController.open(asked)
            // Null when it is gone and the widget doesn't know it yet; the app then just opens.
            is HomeShortcut -> homeShortcuts.routeOf(asked.id)?.let(navController::openShortcut)
        }
        shortcuts.consume(asked)
    }

    val openCrashReport = { navController.navigateOnce(CrashReportRoute) }
    CrashReportQuestion(AppInfo.SUPPORT_EMAIL, onView = openCrashReport)

    NavHost(
        navController = navController,
        startDestination = HomeRoute,
    ) {
        composable<HomeRoute> {
            val viewModel: HomeViewModel = koinViewModel()
            val today by viewModel.today.collectAsStateWithLifecycle()
            // A counter opened from a shortcut or the widget leads back here, not to the list.
            LaunchedEffect(Unit) { viewModel.lockReachedCounts() }
            HomeScreen(
                tiles = homeTiles(navController, japaStatus(today.japa), sankalpaStatus(today.actionsLeft)),
                shortcuts = {
                    HomeShortcuts(
                        onOpen = { navController.navigateOnce(it.route) },
                        onEdit = { navController.navigateOnce(EditShortcutsRoute) },
                    )
                },
            )
        }
        counterSection(navController, onOpenMore = { navController.navigateOnce(MoreRoute) }, onBackFromList = back)
        sankalpaSection(
            onBack = back,
            onNewVow = { navController.navigateOnce(NewVowRoute) },
            onEditVow = { navController.navigateOnce(EditVowRoute(it)) },
        )
        breathSection(onBack = back)
        lotusSection(navController, onBack = back)
        silenceSection(navController, onBack = back)
        reminderSection(onBack = back)
        settingsSection(
            navController = navController,
            settingsFields = { settings, onChange -> GlobalSettingsFields(settings, onChange = onChange) },
            others = OpenOtherPages(
                shortcuts = { navController.navigateOnce(EditShortcutsRoute) },
                reminders = { navController.navigateOnce(ReminderRoute) },
                backup = { navController.navigateOnce(BackupRoute) },
                cleanup = { navController.navigateOnce(CleanupRoute) },
                crashReport = openCrashReport,
            ),
            hasCrashReport = { hasCrashReport() },
            onBack = back,
        )
        backupSection(navController, onBack = back)
        shortcutsSection(onBack = back)
        crashSection(AppInfo.SUPPORT_EMAIL, onBack = back)
    }
}

/**
 * Opens the section of [shortcut], from which Back leads to Home. The Breathe page is kept, below the new one if
 * need be, because a paused session would end with it. A silence goes on without its page.
 */
fun NavController.open(shortcut: Shortcut) {
    val (route, type) = when (shortcut) {
        Shortcut.JAPA -> CountListRoute to CountListRoute::class
        Shortcut.SANKALPA -> SankalpaRoute() to SankalpaRoute::class
        Shortcut.BREATHE -> BreathRoute() to BreathRoute::class
        Shortcut.SILENCE -> SilenceRoute to SilenceRoute::class
        Shortcut.LOTUS -> LotusRoute to LotusRoute::class
    }
    if (currentDestination?.hasRoute(type) == true) return
    if (shortcut == Shortcut.BREATHE && popBackStack<BreathRoute>(inclusive = false)) return
    openAboveHome(route)
}

/**
 * Opens the page of one of Home's shortcuts, from which Back leads to Home. A Breathe page is kept as in [open]; one
 * with another rhythm stays below the new one. The Breathe page without a rhythm is the section itself.
 */
fun NavController.openShortcut(route: Any) {
    if (route == BreathRoute()) return open(Shortcut.BREATHE)
    val existing = entryOrNull { getBackStackEntry(route) }
    if (existing != null && existing == currentBackStackEntry) return
    val isOpenBelow = route is BreathRoute && breathPage()?.toRoute<BreathRoute>() == route
    if (!isOpenBelow || !popBackStack<BreathRoute>(inclusive = false)) openAboveHome(route)
}

fun NavController.openAboveHome(route: Any) {
    val isBreathing = breathPage() != null
    navigate(route) { if (isBreathing) popUpTo<BreathRoute>() else popUpTo(HomeRoute) }
}

/** The latest one, with any rhythm chosen. */
fun NavController.breathPage(): NavBackStackEntry? = entryOrNull { getBackStackEntry<BreathRoute>() }

fun entryOrNull(find: () -> NavBackStackEntry): NavBackStackEntry? = try {
    find()
} catch (_: IllegalArgumentException) {
    null
}

/** "324 today · 3 malas"; null before the day's first japa. */
@Composable
fun japaStatus(japa: Long): String? {
    val malas = (japa / MALA_BEADS).toInt()
    return when {
        japa == 0L -> null
        malas == 0 -> stringResource(Res.string.home_japa_today, formatCount(japa))
        else -> pluralStringResource(Res.plurals.home_japa_today_malas, malas, formatCount(japa), formatCount(malas))
    }
}

/** "2 actions left today"; null when no sankalpa asks for anything today. */
@Composable
fun sankalpaStatus(actionsLeft: Int?): String? = when (actionsLeft) {
    null -> null
    0 -> stringResource(Res.string.home_sankalpa_done)
    else -> pluralStringResource(Res.plurals.home_sankalpa_left, actionsLeft, formatCount(actionsLeft))
}

/** Home's tiles, in order. New sections add a tile here. */
fun homeTiles(navController: NavController, japa: String?, sankalpa: String?): List<HomeTile> = buildList {
    add(
        HomeTile("japa", TileIcons.Japa, Res.string.home_japa, Res.string.home_japa_sub, japa) {
            navController.navigateOnce(CountListRoute)
        },
    )
    add(
        HomeTile("sankalpa", TileIcons.Sankalpa, Res.string.home_sankalpa, Res.string.home_sankalpa_sub, sankalpa) {
            navController.navigateOnce(SankalpaRoute())
        },
    )
    add(
        HomeTile("breath", TileIcons.Breathe, Res.string.home_breath, Res.string.home_breath_sub) {
            navController.navigateOnce(BreathRoute())
        },
    )
    add(
        HomeTile("silence", TileIcons.Silence, Res.string.home_silence, Res.string.home_silence_sub) {
            navController.navigateOnce(SilenceRoute)
        },
    )
    add(
        HomeTile("lotus", TileIcons.Lotus, Res.string.home_lotus, Res.string.home_lotus_sub) {
            navController.navigateOnce(LotusRoute)
        },
    )
    add(
        HomeTile("more", TileIcons.More, Res.string.home_more, Res.string.home_more_sub) {
            navController.navigateOnce(MoreRoute)
        },
    )
}
