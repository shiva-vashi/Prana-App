package com.shivavashi.prana.feature.counter.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.UpdateCounterSettingsUseCase
import com.shivavashi.prana.model.CounterSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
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
class SettingsViewModel(
    private val observe: ObserveCounterSettingsUseCase,
    private val update: UpdateCounterSettingsUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    /** How many changes are still being saved. */
    private var saving = 0

    /** Shows what is stored; stopped while [saving], when that lacks the newest changes. */
    private var showingStored: Job = showStored()

    private fun showStored(): Job =
        observe().onEach { stored -> _state.update { it.copy(settings = stored) } }.launchIn(viewModelScope)

    fun onIntent(intent: SettingsIntent) {
        when (intent) {
            is SettingsIntent.Change -> save(intent.change)
            SettingsIntent.MessageShown -> _state.update { it.copy(saveFailed = false) }
        }
    }

    /** Shows [change] at once. After the last save the stored settings are read again, which undoes a failed one. */
    private fun save(change: (CounterSettings) -> CounterSettings) {
        saving++
        showingStored.cancel()
        _state.update { it.copy(settings = it.settings?.let(change)) }
        viewModelScope.launch {
            if (update(change) is Outcome.Failure) _state.update { it.copy(saveFailed = true) }
            saving--
            if (saving == 0) showingStored = showStored()
        }
    }
}
