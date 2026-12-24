package com.shivavashi.prana.feature.settings

import com.shivavashi.prana.feature.settings.generated.resources.Res
import com.shivavashi.prana.feature.settings.generated.resources.privacy_backups_body
import com.shivavashi.prana.feature.settings.generated.resources.privacy_backups_title
import com.shivavashi.prana.feature.settings.generated.resources.privacy_changes_body
import com.shivavashi.prana.feature.settings.generated.resources.privacy_changes_title
import com.shivavashi.prana.feature.settings.generated.resources.privacy_children_body
import com.shivavashi.prana.feature.settings.generated.resources.privacy_children_title
import com.shivavashi.prana.feature.settings.generated.resources.privacy_contact_body
import com.shivavashi.prana.feature.settings.generated.resources.privacy_contact_title
import com.shivavashi.prana.feature.settings.generated.resources.privacy_crash_body
import com.shivavashi.prana.feature.settings.generated.resources.privacy_crash_title
import com.shivavashi.prana.feature.settings.generated.resources.privacy_delete_body
import com.shivavashi.prana.feature.settings.generated.resources.privacy_delete_title
import com.shivavashi.prana.feature.settings.generated.resources.privacy_feedback_body
import com.shivavashi.prana.feature.settings.generated.resources.privacy_feedback_title
import com.shivavashi.prana.feature.settings.generated.resources.privacy_keep_body
import com.shivavashi.prana.feature.settings.generated.resources.privacy_keep_title
import com.shivavashi.prana.feature.settings.generated.resources.privacy_notifications_body
import com.shivavashi.prana.feature.settings.generated.resources.privacy_notifications_title
import com.shivavashi.prana.feature.settings.generated.resources.privacy_protect_body
import com.shivavashi.prana.feature.settings.generated.resources.privacy_protect_title
import com.shivavashi.prana.feature.settings.generated.resources.privacy_sends_body
import com.shivavashi.prana.feature.settings.generated.resources.privacy_sends_title
import com.shivavashi.prana.feature.settings.generated.resources.privacy_sharing_body
import com.shivavashi.prana.feature.settings.generated.resources.privacy_sharing_title
import com.shivavashi.prana.feature.settings.generated.resources.privacy_short_body
import com.shivavashi.prana.feature.settings.generated.resources.privacy_short_title
import com.shivavashi.prana.feature.settings.generated.resources.privacy_stores_body
import com.shivavashi.prana.feature.settings.generated.resources.privacy_stores_title
import org.jetbrains.compose.resources.StringResource

/**
 * Public-facing app details, in one place so they're easy to change before
 * publishing. User-facing sentences (tagline, policy text) live in strings.xml;
 * keep the policy text there in sync with docs/privacy-policy.md.
 */
object AppInfo {
    const val NAME = "Prana"
    const val DEVELOPER = "Shiva Vashi"
    const val SUPPORT_EMAIL = "shiva.vashi.hari@gmail.com"

    /** The release build's package (also its Google Play id). */
    const val PACKAGE = "com.shivavashi.prana"

    /** Where people get the Android app. */
    const val PLAY_URL = "https://play.google.com/store/apps/details?id=$PACKAGE"

    /** The latest GitHub Release. The iPhone app links here, because it has no store listing. */
    const val RELEASES_URL = "https://github.com/shiva-vashi/Prana-App/releases/latest"

    /** Public privacy policy: this repo's GitHub Pages site, served from docs/ (see docs/README.md). */
    const val PRIVACY_URL = "https://shiva-vashi.github.io/Prana-App/"
    const val PRIVACY_UPDATED = "24 December 2026"
}

/** A titled block of text; [arg], if any, fills the body's %1$s placeholder. */
data class InfoSection(val title: StringResource, val body: StringResource, val arg: String? = null)

/** The in-app privacy policy. Mirrors docs/privacy-policy.md. */
val privacyPolicy: List<InfoSection> = listOf(
    InfoSection(Res.string.privacy_short_title, Res.string.privacy_short_body, AppInfo.NAME),
    InfoSection(Res.string.privacy_stores_title, Res.string.privacy_stores_body),
    InfoSection(Res.string.privacy_sends_title, Res.string.privacy_sends_body),
    InfoSection(Res.string.privacy_notifications_title, Res.string.privacy_notifications_body),
    InfoSection(Res.string.privacy_sharing_title, Res.string.privacy_sharing_body),
    InfoSection(Res.string.privacy_feedback_title, Res.string.privacy_feedback_body),
    InfoSection(Res.string.privacy_crash_title, Res.string.privacy_crash_body),
    InfoSection(Res.string.privacy_keep_title, Res.string.privacy_keep_body),
    InfoSection(Res.string.privacy_protect_title, Res.string.privacy_protect_body),
    InfoSection(Res.string.privacy_delete_title, Res.string.privacy_delete_body),
    InfoSection(Res.string.privacy_backups_title, Res.string.privacy_backups_body),
    InfoSection(Res.string.privacy_children_title, Res.string.privacy_children_body),
    InfoSection(Res.string.privacy_changes_title, Res.string.privacy_changes_body, AppInfo.PRIVACY_URL),
    InfoSection(Res.string.privacy_contact_title, Res.string.privacy_contact_body, AppInfo.SUPPORT_EMAIL),
)

/** Open-source libraries shipped in the app. */
data class Library(val name: String, val owner: String, val license: String)

val libraries: List<Library> = listOf(
    Library("Kotlin & Kotlin Coroutines", "JetBrains", "Apache License 2.0"),
    Library("kotlinx-datetime", "JetBrains", "Apache License 2.0"),
    Library("kotlinx-serialization", "JetBrains", "Apache License 2.0"),
    Library("Compose Multiplatform", "JetBrains / Google", "Apache License 2.0"),
    Library("Jetpack Compose & Material 3", "Google", "Apache License 2.0"),
    Library("AndroidX Lifecycle, Navigation & Activity", "Google", "Apache License 2.0"),
    Library("Koin", "Kotzilla", "Apache License 2.0"),
    Library("SQLDelight", "Cash App (Block, Inc.)", "Apache License 2.0"),
)
