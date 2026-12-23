package com.shivavashi.prana

import android.content.BroadcastReceiver
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.logging.AppLogger
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import kotlin.time.Duration.Companion.seconds

/**
 * Keeps the broadcast alive while [work] reads the database. A failure is logged instead of closing the app,
 * and the broadcast always finishes in time: a read that keeps failing would otherwise wait for ever.
 */
internal fun <T> T.runAsync(work: suspend () -> Unit) where T : BroadcastReceiver, T : KoinComponent {
    val logger = get<AppLogger>()
    val pending = goAsync()
    val logFailure = CoroutineExceptionHandler { _, error -> logger.error(TAG, "A broadcast's work failed", error) }
    CoroutineScope(get<DispatcherProvider>().main).launch(logFailure) {
        try {
            withTimeoutOrNull(TIME_LIMIT) { work() } ?: logger.error(TAG, "A broadcast's work took too long")
        } finally {
            pending.finish()
        }
    }
}

private const val TAG = "Broadcast"

/** Android reports the app as not responding after 10 seconds. */
private val TIME_LIMIT = 8.seconds
