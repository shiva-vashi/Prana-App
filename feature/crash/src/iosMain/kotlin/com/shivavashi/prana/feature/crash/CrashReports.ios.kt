package com.shivavashi.prana.feature.crash

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import platform.Foundation.NSBundle
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.writeToFile
import platform.UIKit.UIDevice
import platform.posix.uname
import platform.posix.utsname
import kotlin.experimental.ExperimentalNativeApi

internal actual fun Throwable.typeName(): String = this::class.qualifiedName ?: "Unknown error"

@OptIn(ExperimentalNativeApi::class)
internal actual fun Throwable.frames(): List<String> = getStackTrace().toList()

/** e.g. "1.0.0 (1)". */
private fun appVersion(): String {
    val info = NSBundle.mainBundle.infoDictionary.orEmpty()
    return "${info["CFBundleShortVersionString"]} (${info["CFBundleVersion"]})"
}

/** e.g. "iOS 26.0 · iPhone17,1"; "arm64" on the simulator. */
@OptIn(ExperimentalForeignApi::class)
private fun deviceInfo(): String = memScoped {
    val info = alloc<utsname>()
    uname(info.ptr)
    "iOS ${UIDevice.currentDevice.systemVersion} · ${info.machine.toKString()}"
}

/** The report's file, for the share sheet. */
internal fun crashReportPath(): String = path(REPORT)

private fun path(name: String) =
    "${NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true).first()}/$name"

@OptIn(ExperimentalForeignApi::class)
class IosCrashReportPlatform : CrashReportPlatform {

    override val details: String get() = "Prana ${appVersion()}\n${deviceInfo()}"

    override fun read(name: String): String? = NSString.stringWithContentsOfFile(path(name), NSUTF8StringEncoding, null)

    @Suppress("CAST_NEVER_SUCCEEDS")
    override fun write(name: String, text: String) {
        (text as NSString).writeToFile(path(name), atomically = true, encoding = NSUTF8StringEncoding, error = null)
    }

    override fun delete(name: String) {
        NSFileManager.defaultManager.removeItemAtPath(path(name), null)
    }
}

/** Records each crash in Kotlin code from now on; the app then closes as it always does. */
@OptIn(ExperimentalNativeApi::class)
fun CrashReports.recordCrashes() {
    // Filled in after, because the hook from before is only known once this one is set.
    var before: ReportUnhandledExceptionHook? = null
    before = setUnhandledExceptionHook { error ->
        try {
            record(error)
        } finally {
            // With a hook set, closing the app is up to the hook.
            before?.invoke(error) ?: terminateWithUnhandledException(error)
        }
    }
}
