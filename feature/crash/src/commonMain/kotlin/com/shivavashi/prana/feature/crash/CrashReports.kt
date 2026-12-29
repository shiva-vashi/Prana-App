package com.shivavashi.prana.feature.crash

import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.domain.repository.CrashReportEraser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Clock

/** What the phone supplies for [CrashReports]. */
interface CrashReportPlatform {
    /** The app's version and the phone, one to a line. */
    val details: String

    /** The text of the file [name], or null without one. The files are in the cache, which no backup holds. */
    fun read(name: String): String?
    fun write(name: String, text: String)
    fun delete(name: String)
}

/** The report of the last crash. */
data class CrashReport(
    val text: String,
    /** The user has already been asked whether to send it. */
    val isAsked: Boolean,
)

/**
 * Keeps a report of the last crash on the phone, for the user to read, send or delete. It never leaves the phone by
 * itself. Apart from [latest], everything here reads or writes a file. Only [record] throws when that fails, as on a
 * full disk; the others log it.
 */
class CrashReports(
    private val platform: CrashReportPlatform,
    private val clock: Clock,
    private val logger: AppLogger,
) : CrashReportEraser {

    private val _latest = MutableStateFlow<CrashReport?>(null)

    /** Null without a report, and until [load] has run. */
    val latest: StateFlow<CrashReport?> = _latest.asStateFlow()

    /** Called while the app is closing, so it only writes the file. A newer report replaces an older one. */
    fun record(error: Throwable) {
        platform.write(REPORT, "${platform.details}\nTime: ${clock.now()}\n\n${error.traceWithoutMessages()}\n")
        platform.delete(ASKED)
    }

    fun load() = logged {
        _latest.value = platform.read(REPORT)?.let { CrashReport(it, isAsked = platform.read(ASKED) != null) }
    }

    fun markAsked() {
        // First, so that the question goes away even if this can't be saved.
        _latest.update { it?.copy(isAsked = true) }
        logged { platform.write(ASKED, "") }
    }

    override fun delete() {
        logged {
            platform.delete(REPORT)
            platform.delete(ASKED)
        }
        load()
    }

    @Suppress("TooGenericExceptionCaught")
    fun logged(work: () -> Unit) = try {
        work()
    } catch (error: Exception) {
        logger.error("CrashReports", "Reading or writing the crash report failed", error)
    }

    private companion object {
        const val ASKED = "asked"
    }
}

/** The name of the report's file, which is also what the email shows. */
internal const val REPORT = "prana-crash-report.txt"

/**
 * The error and what caused it, as class names and places in the code. Their messages are left out, because they can
 * hold the user's own words, such as the title of a count.
 */
internal fun Throwable.traceWithoutMessages(): String =
    generateSequence(this) { it.cause }.take(MAX_CAUSES).joinToString("\nCaused by: ") { error ->
        (listOf(error.typeName()) + error.frames().take(MAX_FRAMES).map { "    $it" }).joinToString("\n")
    }

internal expect fun Throwable.typeName(): String

/** Where it was thrown, innermost first. */
internal expect fun Throwable.frames(): List<String>

// An endless recursion has a thousand frames, and causes can go round in a circle.
private const val MAX_FRAMES = 100
private const val MAX_CAUSES = 5
