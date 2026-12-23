package com.shivavashi.prana.designsystem

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController

/** Presents [controller] over whatever is on screen. */
fun presentViewController(controller: UIViewController) {
    topViewController()?.presentViewController(controller, animated = true, completion = null)
}

/** Opens the iOS share sheet with [item], a text or a file's NSURL, over whatever is on screen. */
@OptIn(ExperimentalForeignApi::class)
fun presentShareSheet(item: Any) {
    val presenter = topViewController() ?: return
    val sheet = UIActivityViewController(activityItems = listOf(item), applicationActivities = null)
    // On iPad the sheet is a popover and crashes without an anchor; centre it with no arrow.
    sheet.popoverPresentationController?.let { popover ->
        val view = presenter.view
        popover.sourceView = view
        view.bounds.useContents { popover.sourceRect = CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0) }
        popover.permittedArrowDirections = 0u
    }
    presenter.presentViewController(sheet, animated = true, completion = null)
}

private fun topViewController(): UIViewController? {
    val window = UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }
        .firstOrNull { it.keyWindow }
    var top = window?.rootViewController
    while (top?.presentedViewController != null) top = top.presentedViewController
    return top
}
