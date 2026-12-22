package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.BackupRepository
import com.shivavashi.prana.model.BackupData
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.BackupRejection

/** In-memory [BackupRepository]; set [readResult] to what picking a file should give. */
class FakeBackupRepository : BackupRepository {

    var failWrites: Boolean = false
    var exportBytes: ByteArray = byteArrayOf(1, 2, 3)
    var readResult: BackupReadResult = BackupReadResult.Rejected(BackupRejection.INVALID)

    /** What [restore] was last given; null until a restore succeeds. */
    var restored: BackupData? = null
        private set

    override suspend fun export(): Outcome<ByteArray> =
        if (failWrites) Outcome.Failure(AppError.Storage()) else Outcome.Success(exportBytes)

    override suspend fun read(bytes: ByteArray): BackupReadResult = readResult

    override suspend fun restore(data: BackupData): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        restored = data
        return Outcome.Success(Unit)
    }
}
