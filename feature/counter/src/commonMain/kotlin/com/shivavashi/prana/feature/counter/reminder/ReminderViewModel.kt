package com.shivavashi.prana.feature.counter.reminder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.ObserveReminderUseCase
import com.shivavashi.prana.domain.usecase.SaveReminderUseCase
import com.shivavashi.prana.model.Reminder
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalTime

data class ReminderState(
    /** Null until it has loaded. */
    val reminder: Reminder? = null,
    val isAllowed: Boolean = true,
    /** The user wants the reminder on: the page must ask for the notification permission. */
    val asksPermission: Boolean = false,
    /** The user refused the permission when turning the reminder on. */
    val wasRefused: Boolean = false,
    val saveFailed: Boolean = false,
)

sealed interface ReminderIntent {
    data class SetOn(val on: Boolean) : ReminderIntent
    data class SetTime(val time: LocalTime) : ReminderIntent

    /** The page has started asking for the permission. */
    data object PermissionAsked : ReminderIntent
    data object PermissionAnswered : ReminderIntent

    /** The page is on screen again; the permission may have changed in settings. */
    data object Resumed : ReminderIntent
    data object MessageShown : ReminderIntent
}

/** The Daily reminder page: turn it on (once notifications are allowed) and choose its time. */
class ReminderViewModel(
    private val observe: ObserveReminderUseCase,
    private val save: SaveReminderUseCase,
    private val controller: ReminderController,
) : ViewModel() {

    private val _state = MutableStateFlow(ReminderState())
    val state: StateFlow<ReminderState> = _state.asStateFlow()

    /** One change at a time, so the saved reminder and the scheduled one always match. */
    private val changes = Mutex()

    init {
        viewModelScope.launch {
            observe().collect { reminder -> _state.update { it.copy(reminder = reminder) } }
        }
    }

    fun onIntent(intent: ReminderIntent) {
        when (intent) {
            is ReminderIntent.SetOn -> if (intent.on) turnOn() else change { it.copy(isOn = false) }
            is ReminderIntent.SetTime -> change { it.copy(time = intent.time) }
            ReminderIntent.PermissionAsked -> _state.update { it.copy(asksPermission = false) }
            ReminderIntent.PermissionAnswered -> viewModelScope.launch {
                if (checkAllowed()) change { it.copy(isOn = true) } else _state.update { it.copy(wasRefused = true) }
            }
            ReminderIntent.Resumed -> viewModelScope.launch { checkAllowed() }
            ReminderIntent.MessageShown -> _state.update { it.copy(saveFailed = false) }
        }
    }

    private fun turnOn() {
        viewModelScope.launch {
            if (checkAllowed()) change { it.copy(isOn = true) } else _state.update { it.copy(asksPermission = true) }
        }
    }

    private suspend fun checkAllowed(): Boolean {
        val allowed = controller.isAllowed()
        _state.update { it.copy(isAllowed = allowed, wasRefused = it.wasRefused && !allowed) }
        return allowed
    }

    private fun change(edit: (Reminder) -> Reminder) {
        viewModelScope.launch {
            // Leaving the page must not stop between saving the reminder and scheduling it.
            withContext(NonCancellable) {
                changes.withLock { apply(edit(observe().first())) }
            }
        }
    }

    private suspend fun apply(reminder: Reminder) {
        when (save(reminder)) {
            is Outcome.Success -> if (reminder.isOn) controller.schedule(reminder.time) else controller.cancel()
            is Outcome.Failure -> _state.update { it.copy(saveFailed = true) }
        }
    }
}
