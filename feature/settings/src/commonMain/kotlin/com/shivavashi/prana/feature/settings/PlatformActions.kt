package com.shivavashi.prana.feature.settings

import androidx.compose.runtime.Composable

/** Things the More page asks the phone to do. */
interface PlatformActions {
    /** e.g. "1.0.0 (1)". */
    val appVersion: String

    /** e.g. "Android 14 · Google Pixel 8". */
    val deviceInfo: String

    /** The page to share so others can get the app. */
    val downloadUrl: String

    /** Opens the email app with a draft; returns false if no email app is installed. */
    fun sendEmail(to: String, subject: String, body: String): Boolean

    /** Opens the store listing (store app if present, else the web page). */
    fun openStoreListing()

    fun openUrl(url: String)

    /** Whether the phone has a page to choose this app's language. */
    val canChooseLanguage: Boolean

    fun openLanguageSettings()

    fun shareText(text: String)
}

@Composable
expect fun rememberPlatformActions(): PlatformActions
