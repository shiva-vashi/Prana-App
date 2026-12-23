package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.SettingsRepository
import com.shivavashi.prana.model.CounterSettings
import kotlinx.coroutines.flow.Flow

class ObserveCounterSettingsUseCase(private val repository: SettingsRepository) {
    operator fun invoke(): Flow<CounterSettings> = repository.observe()
}

class UpdateCounterSettingsUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(change: (CounterSettings) -> CounterSettings): Outcome<Unit> = repository.update(change)
}
