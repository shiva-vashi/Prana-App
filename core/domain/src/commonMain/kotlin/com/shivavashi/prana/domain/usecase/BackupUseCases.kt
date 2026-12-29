package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.BackupRepository
import com.shivavashi.prana.model.BackupData
import com.shivavashi.prana.model.BackupReadResult

/** Backing everything up, and restoring it. */
class BackupUseCases(private val repository: BackupRepository) {

    suspend fun create(): Outcome<ByteArray> = repository.export()

    suspend fun read(bytes: ByteArray): BackupReadResult = repository.read(bytes)

    suspend fun restore(data: BackupData): Outcome<Unit> = repository.restore(data)
}
