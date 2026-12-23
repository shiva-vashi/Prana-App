package com.shivavashi.prana.feature.crash

import com.shivavashi.prana.common.dispatcher.DefaultDispatcherProvider
import com.shivavashi.prana.common.logging.DefaultLogger
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class CrashReportsTest {

    private val files = mutableMapOf<String, String>()
    private var isFull = false

    private val platform = object : CrashReportPlatform {
        override val details = "Prana 1.0.0 (1)\nAndroid 14 · Google Pixel 8"
        override fun read(name: String) = files[name]
        override fun write(name: String, text: String) {
            if (isFull) throw IOException("No space left")
            files[name] = text
        }
        override fun delete(name: String) {
            files.remove(name)
        }
    }

    private val clock = object : Clock {
        override fun now() = Instant.parse("2026-12-23T08:00:00Z")
    }

    private val reports = CrashReports(platform, clock, DefaultLogger())

    private fun recorded(error: Throwable): CrashReport {
        reports.record(error)
        reports.load()
        return assertNotNull(reports.latest.value)
    }

    @Test
    fun record_keepsTheVersionPhoneTimeAndPlace() {
        val text = recorded(IllegalStateException("x")).text
        assertTrue(text.startsWith("Prana 1.0.0 (1)\nAndroid 14 · Google Pixel 8\nTime: 2026-12-23T08:00:00Z\n"), text)
        assertTrue(
            "java.lang.IllegalStateException\n    at com.shivavashi.prana.feature.crash.CrashReportsTest" in text,
            text,
        )
    }

    @Test
    fun record_leavesOutEveryMessage() {
        val text = recorded(IllegalStateException("Gayatri", IllegalArgumentException("for Amma"))).text
        assertTrue("Caused by: java.lang.IllegalArgumentException" in text, text)
        assertFalse("Gayatri" in text, text)
        assertFalse("Amma" in text, text)
    }

    @Test
    fun record_ofCausesInACircle_ends() {
        val first = IllegalStateException()
        first.initCause(IllegalArgumentException(first))
        assertEquals(4, recorded(first).text.split("Caused by: ").size - 1)
    }

    @Test
    fun markAsked_lastsUntilTheNextCrash() {
        assertFalse(recorded(IllegalStateException()).isAsked)
        reports.markAsked()
        assertEquals(true, reports.latest.value?.isAsked)
        assertFalse(recorded(IllegalArgumentException()).isAsked)
    }

    @Test
    fun markAsked_onAFullPhone_stillEndsTheQuestion() {
        recorded(IllegalStateException())
        isFull = true
        reports.markAsked()
        assertEquals(true, reports.latest.value?.isAsked)
    }

    @Test
    fun theShortcut_isThereBeforeAnyPageLoadedTheReport() {
        val shortcuts = CrashShortcuts(reports, DefaultDispatcherProvider())
        assertEquals(emptyList(), runBlocking { shortcuts.observe().first() })
        reports.record(IllegalStateException())
        assertEquals(listOf("crash"), runBlocking { shortcuts.observe().first() }.map { it.id })
    }

    @Test
    fun delete_leavesNothing() {
        recorded(IllegalStateException())
        reports.markAsked()
        reports.delete()
        assertNull(reports.latest.value)
        assertTrue(files.isEmpty())
    }
}
