package com.shivavashi.prana.feature.breath

import androidx.compose.ui.graphics.vector.ImageVector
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

/** A shortcut for each [BreathPattern]: the Breathe page with that one chosen, ready to start. */
class BreathShortcuts : ShortcutSource {

    override val title: StringResource? = Res.string.breath_title
    override val order = 3

    override fun observe(): Flow<List<AppShortcut>> = flowOf(
        BreathPattern.entries.map { pattern ->
            // The names are in backup files, here and in the last choices.
            AppShortcut(
                id = "breathe:${pattern.name}",
                icon = pattern.icon,
                name = ShortcutName.Text(pattern.label),
                route = BreathRoute(pattern.name),
            )
        },
    )

    private val BreathPattern.icon: ImageVector
        get() = when (this) {
            BreathPattern.EVEN -> PageIcons.Breathe
            BreathPattern.BOX -> PageIcons.BoxBreath
            BreathPattern.OM -> PageIcons.Om
        }
}
