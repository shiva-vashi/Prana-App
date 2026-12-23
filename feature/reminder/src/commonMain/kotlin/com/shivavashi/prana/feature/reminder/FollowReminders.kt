package com.shivavashi.prana.feature.reminder

import com.shivavashi.prana.common.logging.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.retryWhen
import kotlin.time.Duration.Companion.seconds

/**
 * Calls [onChange] with every value for as long as the caller lives. A failure is logged and the next value is
 * still followed, so one error doesn't leave the phone's reminders behind until the app starts again. When this
 * flow itself fails, it is started again a little later.
 */
suspend fun <T> Flow<T>.follow(logger: AppLogger, onChange: suspend (T) -> Unit) = retryWhen { error, attempt ->
    if (error is CancellationException || error !is Exception) return@retryWhen false
    logger.error(TAG, "Following the reminders failed", error)
    delay((attempt + 1).seconds.coerceAtMost(LONGEST_DELAY))
    true
}.collect { value -> logger.logFailure { onChange(value) } }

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
private val LONGEST_DELAY = 30.seconds
