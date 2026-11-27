package com.shivavashi.prana.common.dispatcher

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/**
 * Injected everywhere work is scheduled, so tests can swap in a test dispatcher
 * and nothing hard-codes [Dispatchers] (Section 6).
 */
interface DispatcherProvider {
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
    val main: CoroutineDispatcher
}

/** The IO dispatcher is platform-specific (Dispatchers.IO is JVM/Android-only). */
internal expect val platformIoDispatcher: CoroutineDispatcher

class DefaultDispatcherProvider : DispatcherProvider {
    override val io: CoroutineDispatcher = platformIoDispatcher
    override val default: CoroutineDispatcher = Dispatchers.Default
    override val main: CoroutineDispatcher = Dispatchers.Main
}
