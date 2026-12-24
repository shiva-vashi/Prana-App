package com.shivavashi.prana.feature.backup

import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutName
import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.backup.generated.resources.Res
import com.shivavashi.prana.feature.backup.generated.resources.backup_title
import com.shivavashi.prana.feature.backup.navigation.BackupRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.StringResource

/** The "Back up and restore" page, for Home. */
class BackupShortcuts : ShortcutSource {

    override val title: StringResource? = null
    override val order = 12

    override fun observe(): Flow<List<AppShortcut>> = flowOf(
        listOf(AppShortcut("backup", PageIcons.Backup, ShortcutName.Text(Res.string.backup_title), BackupRoute)),
    )
}
