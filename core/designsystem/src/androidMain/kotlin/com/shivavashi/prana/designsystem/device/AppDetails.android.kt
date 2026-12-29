package com.shivavashi.prana.designsystem.device

import android.content.Context
import android.os.Build

/** e.g. "1.0.0 (1)". */
fun appVersion(context: Context): String {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    return "${info.versionName} (${info.longVersionCode})"
}

/** e.g. "Android 14 · Google Pixel 8". */
fun deviceInfo(): String =
    "Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
