package com.shivavashi.prana.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.flow.whilePageIsOpen
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.UpdateCounterSettingsUseCase
import com.shivavashi.prana.model.CounterSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsState(
    /** Null until they have loaded. */
    val settings: CounterSettings? = null,
    val saveFailed: Boolean = false,
)

sealed interface SettingsIntent {
    /** Saves [change] at once: the page has no Save button. It sets one field and leaves the others alone. */
    data class Change(val change: (CounterSettings) -> CounterSettings) : SettingsIntent
    data object MessageShown : SettingsIntent
}

/** The Settings page: the same settings as the dialog on the Japa page. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModel(
    private val observe: ObserveCounterSettingsUseCase,
    private val update: UpdateCounterSettingsUseCase,
) : ViewModel() {

    /** How many changes were made, and how many of them are no longer being saved. */
    private data class Saves(val started: Int = 0, val finished: Int = 0) {
        val areDone: Boolean get() = started == finished
    }

    private val saves = MutableStateFlow(Saves())
    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.whilePageIsOpen(viewModelScope, showStored())

    /** Shows what is stored, except while a change is being saved: what is stored lacks the newest changes then. */
    private fun showStored(): Flow<CounterSettings> = saves
        .flatMapLatest { if (it.areDone) observe() else emptyFlow() }
        .onEach { stored -> if (saves.value.areDone) _state.update { it.copy(settings = stored) } }

    fun onIntent(intent: SettingsIntent) {
        when (intent) {
            is SettingsIntent.Change -> save(intent.change)
            SettingsIntent.MessageShown -> _state.update { it.copy(saveFailed = false) }
        }
    }

    /** Shows [change] at once. After the last save the stored settings are read again, which undoes a failed one. */
    private fun save(change: (CounterSettings) -> CounterSettings) {
        saves.update { it.copy(started = it.started + 1) }
        _state.update { it.copy(settings = it.settings?.let(change)) }
        viewModelScope.launch {
            if (update(change) is Outcome.Failure) _state.update { it.copy(saveFailed = true) }
            saves.update { it.copy(finished = it.finished + 1) }
        }
    }
}
