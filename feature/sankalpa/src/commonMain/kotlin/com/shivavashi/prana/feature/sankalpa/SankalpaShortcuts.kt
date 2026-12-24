package com.shivavashi.prana.feature.sankalpa

import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutName
import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.domain.usecase.ObserveVowsUseCase
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_new
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_shortcut_all
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_title
import com.shivavashi.prana.feature.sankalpa.navigation.NewVowRoute
import com.shivavashi.prana.feature.sankalpa.navigation.SankalpaRoute
import com.shivavashi.prana.model.ShortcutTarget
import com.shivavashi.prana.model.VowStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.StringResource

/** The user's active vows, and making one, for Home. */
class SankalpaShortcuts(private val vows: ObserveVowsUseCase) : ShortcutSource {

    override val title: StringResource? = Res.string.sankalpa_title
    override val order = 2

    override fun observe(): Flow<List<AppShortcut>> = vows().map { vows ->
        val active = vows.filter { it.status == VowStatus.ACTIVE }.map { vow ->
            AppShortcut(
                ShortcutTarget.VOW.idOf(vow.id),
                PageIcons.Sankalpa,
                ShortcutName.Own(vow.name),
                SankalpaRoute(vow.id),
            )
        }
        active + listOf(
            AppShortcut(
                "sankalpa",
                PageIcons.Sankalpa,
                ShortcutName.Text(Res.string.sankalpa_shortcut_all),
                SankalpaRoute(),
            ),
            AppShortcut("sankalpa.new", PageIcons.NewSankalpa, ShortcutName.Text(Res.string.sankalpa_new), NewVowRoute),
        )
    }
}
