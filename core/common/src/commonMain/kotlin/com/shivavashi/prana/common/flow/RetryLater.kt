package com.shivavashi.prana.common.flow

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.retryWhen
import kotlin.time.Duration.Companion.seconds

/**
 * Starts this flow again when it fails: after 1 second, then 2, 3 and so on up to half a minute. Each failure goes to
 * [onFailure] first. Being cancelled is no failure.
 */
fun <T> Flow<T>.retryLater(onFailure: (Exception) -> Unit): Flow<T> = retryWhen { error, attempt ->
    if (error is CancellationException || error !is Exception) return@retryWhen false
    onFailure(error)
    delay((attempt + 1).seconds.coerceAtMost(LONGEST_DELAY))
    true
}

private val LONGEST_DELAY = 30.seconds
