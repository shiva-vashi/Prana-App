package com.shivavashi.prana.feature.settings

import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutName
import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.settings.generated.resources.Res
import com.shivavashi.prana.feature.settings.generated.resources.more_about
import com.shivavashi.prana.feature.settings.generated.resources.more_licences
import com.shivavashi.prana.feature.settings.generated.resources.more_privacy
import com.shivavashi.prana.feature.settings.generated.resources.more_title
import com.shivavashi.prana.feature.settings.generated.resources.settings_title
import com.shivavashi.prana.feature.settings.navigation.AboutRoute
import com.shivavashi.prana.feature.settings.navigation.LicensesRoute
import com.shivavashi.prana.feature.settings.navigation.MoreRoute
import com.shivavashi.prana.feature.settings.navigation.PrivacyRoute
import com.shivavashi.prana.feature.settings.navigation.SettingsRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.StringResource

/** The Settings page, for Home. The backup page comes between it and [AboutAppShortcuts]. */
class SettingsShortcuts : ShortcutSource {

    override val title: StringResource? = null
    override val order = 11

    override fun observe(): Flow<List<AppShortcut>> = flowOf(
        listOf(AppShortcut("settings", "⚙️", ShortcutName.Text(Res.string.settings_title), SettingsRoute)),
    )
}

/** The pages about the app and the More page, for Home. */
class AboutAppShortcuts : ShortcutSource {

    override val title: StringResource? = null
    override val order = 13

    override fun observe(): Flow<List<AppShortcut>> = flowOf(
        listOf(
            AppShortcut("privacy", "🔒", ShortcutName.Text(Res.string.more_privacy), PrivacyRoute),
            AppShortcut("about", "ℹ️", ShortcutName.Text(Res.string.more_about), AboutRoute),
            AppShortcut("licences", "📄", ShortcutName.Text(Res.string.more_licences), LicensesRoute),
            AppShortcut("more", "≡", ShortcutName.Text(Res.string.more_title), MoreRoute),
        ),
    )
}
