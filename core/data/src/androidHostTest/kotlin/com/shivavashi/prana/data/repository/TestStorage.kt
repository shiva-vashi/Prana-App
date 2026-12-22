package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.logging.AppLogger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** Runs everything at once, on the test's own thread. */
internal val testDispatchers = object : DispatcherProvider {
    private val immediate: CoroutineDispatcher = Dispatchers.Unconfined
    override val io = immediate
    override val default = immediate
    override val main = immediate
}

/** Keeps what was logged as an error. */
internal class RecordingLogger : AppLogger {
    data class Entry(val message: String, val cause: Throwable?)

    val errors = mutableListOf<Entry>()

    override fun debug(tag: String, message: String) = Unit
    override fun info(tag: String, message: String) = Unit
    override fun warn(tag: String, message: String, throwable: Throwable?) = Unit
    override fun error(tag: String, message: String, throwable: Throwable?) {
        errors += Entry(message, throwable)
    }
}

internal fun testStorage(logger: AppLogger = RecordingLogger()) = StorageAccess(testDispatchers, logger)
