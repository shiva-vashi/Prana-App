package com.shivavashi.prana.feature.crash

import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutName
import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.crash.generated.resources.Res
import com.shivavashi.prana.feature.crash.generated.resources.crash_title
import com.shivavashi.prana.feature.crash.navigation.CrashReportRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource

/** The crash report, for Home, while there is one. */
class CrashShortcuts(private val reports: CrashReports, private val dispatchers: DispatcherProvider) : ShortcutSource {

    override val title: StringResource? = null
    override val order = 14

    // Loads the report itself: the widget asks before any page has done it.
    override fun observe(): Flow<List<AppShortcut>> = flow {
        withContext(dispatchers.io) { reports.load() }
        emitAll(reports.latest)
    }.map { report ->
        listOfNotNull(
            report?.let {
                AppShortcut("crash", PageIcons.CrashReport, ShortcutName.Text(Res.string.crash_title), CrashReportRoute)
            },
        )
    }
}
