package com.shivavashi.prana.feature.reminder

import com.shivavashi.prana.common.flow.retryLater
import com.shivavashi.prana.common.logging.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

/**
 * Calls [onChange] with every value for as long as the caller lives. A failure is logged and the next value is
 * still followed, so one error doesn't leave the phone's reminders behind until the app starts again. When this
 * flow itself fails, it is started again a little later.
 */
suspend fun <T> Flow<T>.follow(logger: AppLogger, onChange: suspend (T) -> Unit) =
    retryLater { error -> logger.error(TAG, "Following the reminders failed", error) }
        .collect { value -> logger.logFailure { onChange(value) } }

/** Runs [work] and logs its exception instead of throwing it, so that what comes next still happens. */
@Suppress("TooGenericExceptionCaught")
suspend fun AppLogger.logFailure(work: suspend () -> Unit) = try {
    work()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    error(TAG, "Setting a reminder failed", error)
}

private const val TAG = "Reminders"
