package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.CleanupAmounts
import com.shivavashi.prana.model.CleanupPart
import kotlinx.coroutines.flow.Flow

/** Erases what the app has stored on this phone. Backup files stay. */
interface CleanupRepository {
    fun observeAmounts(): Flow<CleanupAmounts>

    /**
     * Erases [parts] for good, in one transaction: on failure, nothing changes. The widgets' buttons and the crash
     * report follow after it. If only they fail, that is logged and the rest is still erased.
     */
    suspend fun erase(parts: Set<CleanupPart>): Outcome<Unit>
}

/** The crash report, which is a file and not in the database. */
fun interface CrashReportEraser {
    /** Logs a failure and never throws. */
    fun delete()
}
