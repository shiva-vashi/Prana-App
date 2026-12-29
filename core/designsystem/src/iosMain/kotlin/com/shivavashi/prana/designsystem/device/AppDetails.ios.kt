package com.shivavashi.prana.designsystem.device

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import platform.Foundation.NSBundle
import platform.UIKit.UIDevice
import platform.posix.uname
import platform.posix.utsname

/** e.g. "1.0.0 (1)". */
fun appVersion(): String {
    val info = NSBundle.mainBundle.infoDictionary.orEmpty()
    return "${info["CFBundleShortVersionString"]} (${info["CFBundleVersion"]})"
}

/** e.g. "iOS 26.0 · iPhone17,1"; "arm64" on the simulator. */
@OptIn(ExperimentalForeignApi::class)
fun deviceInfo(): String = memScoped {
    val info = alloc<utsname>()
    uname(info.ptr)
    "iOS ${UIDevice.currentDevice.systemVersion} · ${info.machine.toKString()}"
}
