package com.shivavashi.prana.analytics

import com.shivavashi.prana.common.logging.AppLogger

/** Typed, reviewed event hierarchy — no stringly-typed names in features. */
sealed interface AnalyticsEvent {
    val name: String

    data object CounterOpened : AnalyticsEvent {
        override val name: String = "counter_opened"
    }

    data object SessionCompleted : AnalyticsEvent {
        override val name: String = "session_completed"
    }
}

/** Vendor-neutral analytics (Section 15). Opt-in / anonymous by construction. */
interface AnalyticsTracker {
    fun track(event: AnalyticsEvent)
}

/** Drops every event — used when the user has not consented. */
class NoOpAnalyticsTracker : AnalyticsTracker {
    override fun track(event: AnalyticsEvent) = Unit
}

/** Logs events so instrumentation can be verified locally without a vendor. */
class DebugAnalyticsTracker(private val logger: AppLogger) : AnalyticsTracker {
    override fun track(event: AnalyticsEvent) = logger.debug("Analytics", event.name)
}
