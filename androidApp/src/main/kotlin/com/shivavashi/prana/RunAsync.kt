package com.shivavashi.prana

import android.content.BroadcastReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Keeps the broadcast alive while [work] reads the database. */
internal fun BroadcastReceiver.runAsync(work: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.Main.immediate).launch {
        try {
            work()
        } finally {
            pending.finish()
        }
    }
}
