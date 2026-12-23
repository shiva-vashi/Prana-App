package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.BackupData
import com.shivavashi.prana.model.BackupReadResult

/** Saves all the app's data to a file's bytes and puts it back. */
interface BackupRepository {
    /** The bytes of a backup of everything in the app now. */
    suspend fun export(): Outcome<ByteArray>

    /** Checks [bytes] completely. Changes nothing. */
    suspend fun read(bytes: ByteArray): BackupReadResult

    /**
     * Replaces all data with [data] in one transaction: on failure, nothing changes. The widgets' buttons follow after
     * it. If only they fail, that is logged and the restore still succeeds, because the data has been replaced.
     */
    suspend fun restore(data: BackupData): Outcome<Unit>
}
