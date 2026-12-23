package com.shivavashi.prana.feature.silence

import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutName
import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.silence.generated.resources.Res
import com.shivavashi.prana.feature.silence.generated.resources.silence_shortcut_insights
import com.shivavashi.prana.feature.silence.generated.resources.silence_title
import com.shivavashi.prana.feature.silence.navigation.SilenceInsightsRoute
import com.shivavashi.prana.feature.silence.navigation.SilenceRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.StringResource

/** The timer and its insights, for Home. */
class SilenceShortcuts : ShortcutSource {

    override val title: StringResource? = Res.string.silence_title
    override val order = 4

    override fun observe(): Flow<List<AppShortcut>> = flowOf(
        listOf(
            AppShortcut("silence", PageIcons.Silence, ShortcutName.Text(Res.string.silence_title), SilenceRoute),
            AppShortcut(
                "silence.insights",
                PageIcons.Insights,
                ShortcutName.Text(Res.string.silence_shortcut_insights),
                SilenceInsightsRoute,
                isDefault = true,
            ),
        ),
    )
}
