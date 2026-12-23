package com.shivavashi.prana.feature.crash

import android.content.Context
import android.os.Build
import java.io.File

internal actual fun Throwable.typeName(): String = javaClass.name

internal actual fun Throwable.frames(): List<String> = stackTrace.map { "at $it" }

/** e.g. "1.0.0 (1)". */
private fun appVersion(context: Context): String {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    return "${info.versionName} (${info.longVersionCode})"
}

/** e.g. "Android 14 · Google Pixel 8". */
private fun deviceInfo(): String =
    "Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"

/** The report, to attach to an email. This module's shared_files.xml lets other apps be given this folder's files. */
internal fun crashReportFile(context: Context) = File(crashFolder(context), REPORT)

private fun crashFolder(context: Context) = File(context.cacheDir, "crash")

class AndroidCrashReportPlatform(private val context: Context) : CrashReportPlatform {

    override val details: String get() = "Prana ${appVersion(context)}\n${deviceInfo()}"

    private fun file(name: String) = File(crashFolder(context), name)

    override fun read(name: String): String? = file(name).takeIf { it.exists() }?.readText()
    override fun write(name: String, text: String) {
        crashFolder(context).mkdirs()
        file(name).writeText(text)
    }

    override fun delete(name: String) {
        file(name).delete()
    }
}

/** Records each crash from now on, then lets Android close the app as it always does. */
fun CrashReports.recordCrashes() {
    val system = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, error ->
        // Whatever goes wrong here, such as a full disk, must not hide the crash itself.
        try {
            record(error)
        } finally {
            system?.uncaughtException(thread, error)
        }
    }
}
