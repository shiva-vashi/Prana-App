package com.shivavashi.prana.analytics

/**
 * Vendor-neutral crash reporting (Section 15). Features depend on this, never on
 * a vendor SDK, so swapping Crashlytics/Sentry is a one-module change.
 */
interface CrashReporter {
    fun recordException(throwable: Throwable, context: Map<String, String> = emptyMap())
    fun log(message: String)
    fun setKey(key: String, value: String)
}

/** Default for debug builds; a real vendor impl is wired in release, later. */
class NoOpCrashReporter : CrashReporter {
    override fun recordException(throwable: Throwable, context: Map<String, String>) = Unit
    override fun log(message: String) = Unit
    override fun setKey(key: String, value: String) = Unit
}
