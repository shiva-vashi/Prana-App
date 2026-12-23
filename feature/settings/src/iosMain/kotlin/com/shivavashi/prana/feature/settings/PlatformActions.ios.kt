package com.shivavashi.prana.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.shivavashi.prana.designsystem.presentShareSheet
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import platform.Foundation.NSBundle
import platform.Foundation.NSCharacterSet
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.stringByAddingPercentEncodingWithAllowedCharacters
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIDevice
import platform.posix.uname
import platform.posix.utsname

@Composable
actual fun rememberPlatformActions(): PlatformActions = remember { IosPlatformActions() }

private class IosPlatformActions : PlatformActions {

    override val appVersion: String = run {
        val info = NSBundle.mainBundle.infoDictionary.orEmpty()
        "${info["CFBundleShortVersionString"]} (${info["CFBundleVersion"]})"
    }

    override val deviceInfo: String = "iOS ${UIDevice.currentDevice.systemVersion} · ${machineName()}"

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

    private fun open(url: NSURL) {
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}

/** e.g. "iPhone17,1"; "arm64" on the simulator. */
@OptIn(ExperimentalForeignApi::class)
private fun machineName(): String = memScoped {
    val info = alloc<utsname>()
    uname(info.ptr)
    info.machine.toKString()
}

/** RFC 3986 unreserved characters; everything else (including & = ? +) is percent-encoded. */
private val unreserved = NSCharacterSet.characterSetWithCharactersInString(
    "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~",
)

@Suppress("CAST_NEVER_SUCCEEDS")
private fun String.percentEncoded(): String =
    (this as NSString).stringByAddingPercentEncodingWithAllowedCharacters(unreserved).orEmpty()
