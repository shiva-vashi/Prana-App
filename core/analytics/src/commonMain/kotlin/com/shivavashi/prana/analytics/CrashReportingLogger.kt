package com.shivavashi.prana.analytics

import com.shivavashi.prana.common.logging.AppLogger

/**
 * Decorates a logger so error-level logs also reach the crash reporter's
 * non-fatal log (Section 15). Wire this as the AppLogger in release builds.
 */
class CrashReportingLogger(
    private val delegate: AppLogger,
    private val crashReporter: CrashReporter,
) : AppLogger {
    override fun debug(tag: String, message: String) = delegate.debug(tag, message)
    override fun info(tag: String, message: String) = delegate.info(tag, message)
    override fun warn(tag: String, message: String, throwable: Throwable?) = delegate.warn(tag, message, throwable)

    override fun error(tag: String, message: String, throwable: Throwable?) {
        delegate.error(tag, message, throwable)
        if (throwable != null) {
            crashReporter.recordException(throwable, mapOf("tag" to tag))
        } else {
            crashReporter.log("$tag: $message")
        }
    }
}
