package com.shivavashi.prana

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.shivavashi.prana.feature.counter.common.LocalVolumeKeys
import com.shivavashi.prana.feature.counter.common.VolumeKeys
import com.shivavashi.prana.feature.counter.groups.IncomingGroupLinks
import org.koin.android.ext.android.inject

/**
 * Single-activity host. All UI lives in the shared [App] composable
 * (commonMain) so iOS/desktop can reuse it later without a rewrite.
 */
class MainActivity : ComponentActivity() {

    private val groupLinks: IncomingGroupLinks by inject()
    private val volumeKeys = VolumeKeys()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) offerGroupLink(intent)
        setContent {
            // Match status/navigation bar icons to the app's theme, not just the phone's.
            CompositionLocalProvider(LocalVolumeKeys provides volumeKeys) {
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
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        offerGroupLink(intent)
    }

    // The counter screen can use the volume keys to count.
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        volumeKeys.onKeyEvent(event) || super.onKeyDown(keyCode, event)

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        volumeKeys.onKeyEvent(event) || super.onKeyUp(keyCode, event)

    /** A tapped group share link opens the app; the list screen imports it. */
    private fun offerGroupLink(intent: Intent?) {
        val link = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.dataString ?: return
        groupLinks.offer(link)
    }
}
