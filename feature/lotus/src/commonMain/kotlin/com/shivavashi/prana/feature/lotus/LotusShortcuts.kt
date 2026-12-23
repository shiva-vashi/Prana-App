package com.shivavashi.prana.feature.lotus

import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutName
import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.lotus.generated.resources.Res
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_shortcut_summary
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_title
import com.shivavashi.prana.feature.lotus.navigation.LotusRoute
import com.shivavashi.prana.feature.lotus.navigation.LotusSummaryRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.StringResource

/** The pond and its summary, for Home. */
class LotusShortcuts : ShortcutSource {

    override val title: StringResource? = Res.string.lotus_title
    override val order = 5

    override fun observe(): Flow<List<AppShortcut>> = flowOf(
        listOf(
            AppShortcut("lotus", PageIcons.Lotus, ShortcutName.Text(Res.string.lotus_title), LotusRoute),
            AppShortcut(
                "lotus.summary",
                PageIcons.Insights,
                ShortcutName.Text(Res.string.lotus_shortcut_summary),
                LotusSummaryRoute,
            ),
        ),
    )
}
