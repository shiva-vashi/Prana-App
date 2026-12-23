package com.shivavashi.prana.feature.reminder

import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutName
import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.reminder.generated.resources.Res
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_title
import com.shivavashi.prana.feature.reminder.navigation.ReminderRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.StringResource

/** The Reminders page, for Home. */
class ReminderShortcuts : ShortcutSource {

    override val title: StringResource? = null
    override val order = 10

    override fun observe(): Flow<List<AppShortcut>> = flowOf(
        listOf(
            AppShortcut(
                "reminders",
                PageIcons.Reminder,
                ShortcutName.Text(Res.string.reminder_title),
                ReminderRoute,
                isDefault = true,
            ),
        ),
    )
}
