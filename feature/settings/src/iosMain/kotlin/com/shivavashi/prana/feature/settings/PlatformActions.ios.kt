package com.shivavashi.prana.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.shivavashi.prana.designsystem.device.appVersion
import com.shivavashi.prana.designsystem.device.deviceInfo
import com.shivavashi.prana.designsystem.presentShareSheet
import platform.Foundation.NSCharacterSet
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.stringByAddingPercentEncodingWithAllowedCharacters
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString

@Composable
actual fun rememberPlatformActions(): PlatformActions = remember { IosPlatformActions() }

private class IosPlatformActions : PlatformActions {

    override val appVersion: String = appVersion()

    override val deviceInfo: String = deviceInfo()

    // No App Store listing; the releases page is the only download page.
    override val downloadUrl: String = AppInfo.RELEASES_URL

    override fun sendEmail(to: String, subject: String, body: String): Boolean {
        val url = NSURL.URLWithString("mailto:$to?subject=${subject.percentEncoded()}&body=${body.percentEncoded()}")
            ?.takeIf { UIApplication.sharedApplication.canOpenURL(it) }
            ?: return false
        open(url)
        return true
    }

    override fun openStoreListing() = openUrl(downloadUrl)

    override fun openUrl(url: String) {
        NSURL.URLWithString(url)?.let(::open)
    }

    override val canChooseLanguage: Boolean = true

    override fun openLanguageSettings() = openUrl(UIApplicationOpenSettingsURLString)

    override fun shareText(text: String) = presentShareSheet(text)

    fun open(url: NSURL) {
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}

/** RFC 3986 unreserved characters; everything else (including & = ? +) is percent-encoded. */
private val unreserved = NSCharacterSet.characterSetWithCharactersInString(
    "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~",
)

@Suppress("CAST_NEVER_SUCCEEDS")
fun String.percentEncoded(): String =
    (this as NSString).stringByAddingPercentEncodingWithAllowedCharacters(unreserved).orEmpty()
