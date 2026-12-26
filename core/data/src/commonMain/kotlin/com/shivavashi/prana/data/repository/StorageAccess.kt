package com.shivavashi.prana.data.repository

import app.cash.sqldelight.Query
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.flow.retryLater
import com.shivavashi.prana.common.logging.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * How every repository uses the database: off the main thread, with each failure logged and none thrown.
 * Only the exception is logged, never what was read or written, which can be the user's own words.
 */
class StorageAccess(private val dispatchers: DispatcherProvider, private val logger: AppLogger) {

    /** Gives waiting calls their turn in the order they were made, which IO threads alone wouldn't. */
    private val turns = Mutex()

    /**
     * Runs [block] after every call made before it; an exception becomes [AppError.Storage]. It can't be cancelled:
     * leaving a page must not drop a change that is waiting for its turn.
     */
    suspend fun <T> catching(block: () -> T): Outcome<T> = withContext(NonCancellable) {
        turns.withLock { withContext(dispatchers.io) { attempt(block) } }
    }

    private fun <T> attempt(block: () -> T): Outcome<T> {
        @Suppress("TooGenericExceptionCaught")
        return try {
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
        guarded(query.asFlow().mapToList(dispatchers.io).map { rows -> rows.map(map) }.flowOn(dispatchers.default))

    /** The only row of [query], or null without one, turned into a [T]. */
    fun <R : Any, T> observeOne(query: Query<R>, map: (R?) -> T): Flow<T> =
        guarded(query.asFlow().mapToOneOrNull(dispatchers.io).map { map(it) }.flowOn(dispatchers.default))

    /** What [read] gives, now and after every change to a table that one of [queries] uses. */
    fun <T> observeAll(queries: List<Query<*>>, read: () -> T): Flow<T> =
        guarded(queries.map { it.asFlow() }.merge().conflate().map { read() }.flowOn(dispatchers.io))

    /**
     * Reads again a little later when [flow] fails. Until that works nothing comes, because an empty list
     * would tell the user that their data is gone.
     */
    fun <T> guarded(flow: Flow<T>): Flow<T> =
        flow.retryLater { error -> logger.error(TAG, "Reading the database failed", error) }

    private companion object {
        const val TAG = "Storage"
    }
}
