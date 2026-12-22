package com.shivavashi.prana.data.repository

import app.cash.sqldelight.Query
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.logging.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.seconds

/**
 * How every repository uses the database: off the main thread, with each failure logged and none thrown.
 * Only the exception is logged, never what was read or written, which can be the user's own words.
 */
class StorageAccess(private val dispatchers: DispatcherProvider, private val logger: AppLogger) {

    /** Runs [block]; an exception becomes [AppError.Storage]. */
    suspend fun <T> catching(block: () -> T): Outcome<T> = withContext(dispatchers.io) {
        @Suppress("TooGenericExceptionCaught")
        try {
            Outcome.Success(block())
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logger.error(TAG, "A database operation failed", error)
            Outcome.Failure(AppError.Storage(error))
        }
    }

    /** The rows of [query], each turned into a [T], now and after every change. */
    fun <R : Any, T> observeList(query: Query<R>, map: (R) -> T): Flow<List<T>> =
        guarded(query.asFlow().mapToList(dispatchers.io).map { rows -> rows.map(map) })

    /** The only row of [query], or null without one, turned into a [T]. */
    fun <R : Any, T> observeOne(query: Query<R>, map: (R?) -> T): Flow<T> =
        guarded(query.asFlow().mapToOneOrNull(dispatchers.io).map { map(it) })

    /**
     * Reads again a little later when [flow] fails. Until that works nothing comes, because an empty list
     * would tell the user that their data is gone.
     */
    fun <T> guarded(flow: Flow<T>): Flow<T> = flow.retryWhen { error, attempt ->
        if (error is CancellationException || error !is Exception) return@retryWhen false
        logger.error(TAG, "Reading the database failed", error)
        delay((attempt + 1).seconds.coerceAtMost(LONGEST_DELAY))
        true
    }

    private companion object {
        const val TAG = "Storage"
        val LONGEST_DELAY = 30.seconds
    }
}
