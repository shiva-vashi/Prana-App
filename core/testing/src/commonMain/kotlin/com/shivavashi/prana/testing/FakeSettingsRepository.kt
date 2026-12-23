package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.SettingsRepository
import com.shivavashi.prana.model.CounterSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** In-memory [SettingsRepository], with the defaults at first. Set [failWrites] to make every change fail. */
class FakeSettingsRepository : SettingsRepository {

    var failWrites: Boolean = false

    private val state = MutableStateFlow(CounterSettings())

    override fun observe(): Flow<CounterSettings> = state.asStateFlow()

    override suspend fun update(change: (CounterSettings) -> CounterSettings): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        state.value = change(state.value)
        return Outcome.Success(Unit)
    }
}
