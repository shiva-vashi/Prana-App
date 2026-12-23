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
 * Keeps the broadcast alive while [work], which starts on the main thread, reads the database or a file.
 * A failure is logged instead of closing the app, and the broadcast always finishes in time: a read that keeps
 * failing would otherwise wait for ever. Work that takes too long is cancelled. A database call can't be, so the
 * broadcast doesn't wait for it any longer, and it may still end afterwards.
 */
internal fun <T> T.runAsync(work: suspend () -> Unit) where T : BroadcastReceiver, T : KoinComponent {
    val logger = get<AppLogger>()
    // Null when called outside a broadcast, as when a test calls onUpdate directly.
    val pending: BroadcastReceiver.PendingResult? = goAsync()
    val logFailure = CoroutineExceptionHandler { _, error -> logger.error(TAG, "A broadcast's work failed", error) }
    CoroutineScope(get<DispatcherProvider>().main).launch(logFailure) {
        try {
            // Limits the waiting, not the work: a timeout around the work itself would wait for a database call.
            val job = launch { work() }
            withTimeoutOrNull(TIME_LIMIT) { job.join() } ?: run {
                logger.error(TAG, "A broadcast's work took too long")
                job.cancel()
            }
        } finally {
            pending?.finish()
        }
    }
}

private const val TAG = "Broadcast"

/** Android reports the app as not responding after 10 seconds. */
private val TIME_LIMIT = 8.seconds
