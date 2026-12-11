package com.shivavashi.prana.analytics

import com.shivavashi.prana.common.logging.AppLogger
import kotlin.test.Test
import kotlin.test.assertEquals

class AnalyticsTest {

    private class RecordingLogger : AppLogger {
        val lines = mutableListOf<String>()
        override fun debug(tag: String, message: String) {
            lines += "D $tag $message"
        }
        override fun info(tag: String, message: String) {
            lines += "I $tag $message"
        }
        override fun warn(tag: String, message: String, throwable: Throwable?) {
            lines += "W $tag $message"
        }
        override fun error(tag: String, message: String, throwable: Throwable?) {
            lines += "E $tag $message"
        }
    }

    private class RecordingReporter : CrashReporter {
        val exceptions = mutableListOf<Pair<Throwable, Map<String, String>>>()
        val logs = mutableListOf<String>()
        override fun recordException(throwable: Throwable, context: Map<String, String>) {
            exceptions += throwable to context
        }
        override fun log(message: String) {
            logs += message
        }
        override fun setKey(key: String, value: String) = Unit
    }

    @Test
    fun crashReportingLogger_forwardsErrorsAndPassesOtherLevelsThrough() {
        val logger = RecordingLogger()
        val reporter = RecordingReporter()
        val crashLogger = CrashReportingLogger(logger, reporter)
        val failure = IllegalStateException("disk full")

        crashLogger.debug("Counter", "tap")
        crashLogger.info("Counter", "opened")
        crashLogger.warn("Counter", "slow", null)
        crashLogger.error("Counter", "save failed", failure)
        crashLogger.error("Counter", "no throwable", null)

        val expectedLines = listOf(
            "D Counter tap",
            "I Counter opened",
            "W Counter slow",
            "E Counter save failed",
            "E Counter no throwable",
        )
        assertEquals(expectedLines, logger.lines)
        assertEquals<List<Pair<Throwable, Map<String, String>>>>(
            listOf(failure to mapOf("tag" to "Counter")),
            reporter.exceptions,
        )
        assertEquals(listOf("Counter: no throwable"), reporter.logs)
    }

    @Test
    fun debugTracker_logsEventNames_noOpDropsThem() {
        val logger = RecordingLogger()
        DebugAnalyticsTracker(logger).track(AnalyticsEvent.CounterOpened)
        NoOpAnalyticsTracker().track(AnalyticsEvent.SessionCompleted)
        NoOpCrashReporter().apply {
            recordException(IllegalStateException())
            log("ignored")
            setKey("k", "v")
        }
        assertEquals(listOf("D Analytics counter_opened"), logger.lines)
        assertEquals("session_completed", AnalyticsEvent.SessionCompleted.name)
    }
}
