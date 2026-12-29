package com.shivavashi.prana.feature.breath

import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutName
import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.breath.generated.resources.Res
import com.shivavashi.prana.feature.breath.generated.resources.breath_title
import com.shivavashi.prana.feature.breath.navigation.BreathRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.StringResource

/** The Breathe page with the last rhythm, and one for each [BreathPattern] with that one chosen, ready to start. */
class BreathShortcuts : ShortcutSource {

    override val title: StringResource? = Res.string.breath_title
    override val order = 3

    override fun observe(): Flow<List<AppShortcut>> = flowOf(
        listOf(
            AppShortcut("breathe", PageIcons.Breathe, ShortcutName.Text(Res.string.breath_title), BreathRoute()),
        ) + BreathPattern.entries.map { pattern ->
            // The names are in backup files, here and in the last choices.
            AppShortcut(
                id = "breathe:${pattern.name}",
                icon = pattern.icon,
                name = ShortcutName.Text(pattern.label),
                route = BreathRoute(pattern.name),
            )
        },
    )
}
