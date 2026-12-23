package com.shivavashi.prana.designsystem.device

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import java.util.WeakHashMap

@Composable
actual fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        if (enabled) view.changeHolders(by = 1)
        onDispose { if (enabled) view.changeHolders(by = -1) }
    }
}

/** How many pages keep the screen on, by the view they share: the next page opens before the last one is gone. */
private val screenHolders = WeakHashMap<View, Int>()

private fun View.changeHolders(by: Int) {
    val holders = (screenHolders[this] ?: 0) + by
    screenHolders[this] = holders
    keepScreenOn = holders > 0
}

/** "Remove animations" sets the animator scale to 0. */
@Composable
actual fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

@Composable
actual fun rememberShareText(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) { { text -> shareText(context, text) } }
}

/** Opens Android's share sheet with [text]. */
fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // A phone without a share sheet: nothing to open.
    }
}
