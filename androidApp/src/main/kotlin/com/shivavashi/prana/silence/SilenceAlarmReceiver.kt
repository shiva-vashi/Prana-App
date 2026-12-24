package com.shivavashi.prana.silence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shivavashi.prana.domain.usecase.EndSilenceUseCase
import com.shivavashi.prana.domain.usecase.ObserveSilenceUseCase
import com.shivavashi.prana.feature.silence.SilenceKeeper
import com.shivavashi.prana.model.SilenceSession
import com.shivavashi.prana.runAsync
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.time.Clock
import kotlin.time.Duration

/**
 * Rings the bell when its alarm goes off, closes it when its notification is swiped away or tapped, and sets the
 * alarm again after what drops it: a restart or an app update.
 */
class SilenceAlarmReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val alarm: AndroidSilenceAlarm by inject()
    private val observe: ObserveSilenceUseCase by inject()
    private val end: EndSilenceUseCase by inject()
    private val clock: Clock by inject()

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_DISMISSED -> runAsync {
                try {
                    // Closes the sitting too, or the bell would ring again when the app is opened.
                    running()?.takeIf { it.remaining(clock.now()) == Duration.ZERO }?.let { end(it) }
                } finally {
                    // Only now: a tap opens the app, which would ring a silenced bell again for an open sitting.
                    alarm.silence()
                }
            }
            // Not if it was ended in the meantime.
            ACTION_RING -> runAsync { if (running() != null) alarm.ring() }
            // One whose bell is long over stays quiet; its form waits in the app.
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> runAsync {
                running()?.takeIf { clock.now() < it.endsAt + SilenceKeeper.RING_TIME }
                    ?.let { alarm.schedule(it.endsAt) }
            }
        }
    }

    private suspend fun running(): SilenceSession? = observe().first().firstOrNull { it.isRunning }

    companion object {
        const val ACTION_RING = "com.shivavashi.prana.silence.RING"
        const val ACTION_DISMISSED = "com.shivavashi.prana.silence.DISMISSED"

        /** Closes the bell and its sitting. */
        fun dismissed(context: Context): Intent =
            Intent(context, SilenceAlarmReceiver::class.java).setAction(ACTION_DISMISSED)
    }
}
