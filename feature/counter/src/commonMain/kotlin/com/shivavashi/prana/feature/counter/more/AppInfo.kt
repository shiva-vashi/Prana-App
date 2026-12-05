package com.shivavashi.prana.feature.counter.more

/**
 * Public-facing app details, in one place so they're easy to change before
 * publishing. Keep the privacy policy text in sync with docs/privacy-policy.md.
 */
object AppInfo {
    const val NAME = "Prana"
    const val TAGLINE = "A simple, private japa counter."
    const val DEVELOPER = "Shiva Vashi"
    const val SUPPORT_EMAIL = "shiva.vashi.hari@gmail.com"

    /** The release build's package (a future Play listing would use it). */
    const val PACKAGE = "com.shivavashi.prana"
    const val PLAY_URL = "https://play.google.com/store/apps/details?id=$PACKAGE"

    /** Where people download the app: the latest GitHub Release (Prana.apk). */
    const val RELEASES_URL = "https://github.com/shiva-vashi/Prana-App/releases/latest"

    /** Public privacy policy: this repo's GitHub Pages site, served from docs/ (see docs/README.md). */
    const val PRIVACY_URL = "https://shiva-vashi.github.io/Prana-App/"
    const val PRIVACY_UPDATED = "28 November 2026"
}

/** A titled block of plain text. */
data class InfoSection(val title: String, val body: String)

/** The in-app privacy policy. Mirrors docs/privacy-policy.md. */
val privacyPolicy: List<InfoSection> = listOf(
    InfoSection(
        "In short",
        "${AppInfo.NAME} does not collect, send or share any of your data. Everything you enter stays on your phone.",
    ),
    InfoSection(
        "What the app stores",
        "Your counts, groups, goals, target dates, a daily total of japa for each count (for the Insights " +
            "charts) and settings (view, sound, haptics, theme). They are saved only in the app's private " +
            "storage on your device.",
    ),
    InfoSection(
        "What the app sends",
        "Nothing. The app has no internet permission, no accounts, no ads, no analytics and no tracking.",
    ),
    InfoSection(
        "Sharing a group",
        "If you tap Export on a group, your phone's share menu opens with a message and a link. The link " +
            "contains only that group's name, description, target and target date, never your counts or totals. " +
            "You choose whether and where to send it. When someone opens the link, a page on our website " +
            "(shiva-vashi.github.io) hands the group to the app. Like any web address, the link may appear in " +
            "the website host's (GitHub's) logs. The page stores nothing and has no analytics or tracking.",
    ),
    InfoSection(
        "Feedback emails",
        "If you tap Send feedback, your own email app opens with a pre-filled message that includes the " +
            "app version, Android version and phone model. Nothing is sent unless you send it, and you can " +
            "edit or remove any of it first. We use emails only to reply and improve the app.",
    ),
    InfoSection(
        "Deleting your data",
        "Delete counts and groups in the app, or remove everything by uninstalling the app or clearing " +
            "its storage in your phone's settings. Uninstalling cannot be undone.",
    ),
    InfoSection(
        "Backups",
        "If Android's own device backup is turned on, your phone may include the app's data in its backup " +
            "to your Google account. This is handled by Android, not by the app.",
    ),
    InfoSection(
        "Children",
        "The app is suitable for everyone and collects no information from anyone, including children.",
    ),
    InfoSection(
        "Changes",
        "If this policy changes, the new version will appear in the app and at ${AppInfo.PRIVACY_URL}.",
    ),
    InfoSection("Contact", "Questions? Email ${AppInfo.SUPPORT_EMAIL}."),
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
