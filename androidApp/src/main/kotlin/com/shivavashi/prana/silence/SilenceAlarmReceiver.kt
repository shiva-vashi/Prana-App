package com.shivavashi.prana.silence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shivavashi.prana.domain.usecase.ObserveSilenceUseCase
import com.shivavashi.prana.runAsync
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Rings the bell when its alarm goes off, and ends it when its notification is swiped away. */
class SilenceAlarmReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val alarm: AndroidSilenceAlarm by inject()
    private val observe: ObserveSilenceUseCase by inject()

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_DISMISSED -> alarm.silence()
            // Not if it was ended in the meantime.
            ACTION_RING -> runAsync { if (observe().first().any { it.isRunning }) alarm.ring() }
        }
    }

    companion object {
        const val ACTION_RING = "com.shivavashi.prana.silence.RING"
        const val ACTION_DISMISSED = "com.shivavashi.prana.silence.DISMISSED"
    }
}
