package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.BackupRepository
import com.shivavashi.prana.model.BackupData
import com.shivavashi.prana.model.BackupReadResult

class CreateBackupUseCase(private val repository: BackupRepository) {
    suspend operator fun invoke(): Outcome<ByteArray> = repository.export()
}

class ReadBackupUseCase(private val repository: BackupRepository) {
    suspend operator fun invoke(bytes: ByteArray): BackupReadResult = repository.read(bytes)
}

class RestoreBackupUseCase(private val repository: BackupRepository) {
    suspend operator fun invoke(data: BackupData): Outcome<Unit> = repository.restore(data)
}
