package com.shivavashi.prana.feature.crash

import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutName
import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.crash.generated.resources.Res
import com.shivavashi.prana.feature.crash.generated.resources.crash_title
import com.shivavashi.prana.feature.crash.navigation.CrashReportRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.StringResource

/** The crash report, for Home, while there is one. */
class CrashShortcuts(private val reports: CrashReports) : ShortcutSource {

    override val title: StringResource? = null
    override val order = 12

    override fun observe(): Flow<List<AppShortcut>> = reports.latest.map { report ->
        listOfNotNull(
            report?.let { AppShortcut("crash", "🐞", ShortcutName.Text(Res.string.crash_title), CrashReportRoute) },
        )
    }
}
