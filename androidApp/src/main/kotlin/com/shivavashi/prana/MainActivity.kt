package com.shivavashi.prana

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.shivavashi.prana.feature.counter.groups.IncomingGroupLinks
import com.shivavashi.prana.feature.widget.IncomingShortcuts
import com.shivavashi.prana.feature.widget.ShortcutsWidget
import com.shivavashi.prana.feature.widget.shortcut
import org.koin.android.ext.android.inject

/**
 * Single-activity host. All UI lives in the shared [App] composable
 * (commonMain) so iOS/desktop can reuse it later without a rewrite.
 */
class MainActivity : ComponentActivity() {

    private val groupLinks: IncomingGroupLinks by inject()
    private val shortcuts: IncomingShortcuts by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            // Reopened from Recents, the app gets the link or button it was first opened with once more.
            if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) offer(intent)
            // The language may have been changed in the phone's settings while the app was closed.
            ShortcutsWidget.refresh(applicationContext)
        }
        setContent {
            // Match status/navigation bar icons to the app's theme, not just the phone's.
            App(onDarkThemeChange = { dark ->
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        offer(intent)
    }

    /** A widget button opens its section. A tapped group share link opens the app; the list screen imports it. */
    private fun offer(intent: Intent?) {
        intent?.shortcut()?.let(shortcuts::offer)
        val link = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.dataString ?: return
        groupLinks.offer(link)
    }
}
