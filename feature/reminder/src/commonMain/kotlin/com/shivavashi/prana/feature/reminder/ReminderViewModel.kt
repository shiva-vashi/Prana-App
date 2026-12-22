package com.shivavashi.prana.feature.reminder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.DeleteReminderUseCase
import com.shivavashi.prana.domain.usecase.ObserveRemindersUseCase
import com.shivavashi.prana.domain.usecase.ObserveVowsUseCase
import com.shivavashi.prana.domain.usecase.ReminderItem
import com.shivavashi.prana.domain.usecase.SaveReminderUseCase
import com.shivavashi.prana.model.MAX_REMINDERS
import com.shivavashi.prana.model.Reminder
import com.shivavashi.prana.model.ReminderRepeat
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.time.Duration.Companion.seconds

data class ReminderState(
    /** Null until they have loaded. */
    val reminders: List<ReminderItem>? = null,
    /** The active sankalpas a reminder can be for. */
    val vows: List<Vow> = emptyList(),
    /** See [ReminderController.skipsKeptDays]. */
    val skipsKeptDays: Boolean = true,
    /** See [ReminderController.limitsRepeats]. */
    val limitsRepeats: Boolean = false,
    val isAllowed: Boolean = true,
    /** The user wants a reminder on: the page must ask for the notification permission. */
    val asksPermission: Boolean = false,
    /** The user refused the permission when turning a reminder on. */
    val wasRefused: Boolean = false,
    val saveFailed: Boolean = false,
) {
    val canAdd: Boolean get() = reminders != null && reminders.size < MAX_REMINDERS
    val isAnyOn: Boolean get() = reminders.orEmpty().any { it.isActive }
}

sealed interface ReminderIntent {
    /** A new one, on every day. */
    data class Add(val time: LocalTime) : ReminderIntent
    data class SetOn(val reminder: Reminder, val on: Boolean) : ReminderIntent
    data class SetTime(val id: Long, val time: LocalTime) : ReminderIntent

    /** Adds or removes [day]; the last one can't be removed. */
    data class ToggleDay(val id: Long, val day: DayOfWeek) : ReminderIntent
    data class SetRepeat(val id: Long, val repeat: ReminderRepeat?) : ReminderIntent
    data class SetVow(val id: Long, val vowId: Long?) : ReminderIntent
    data class Delete(val id: Long) : ReminderIntent

    /** The page has started asking for the permission. */
    data object PermissionAsked : ReminderIntent
    data object PermissionAnswered : ReminderIntent

    /** The page is on screen again; the permission may have changed in settings. */
    data object Resumed : ReminderIntent
    data object MessageShown : ReminderIntent
}

/** The Reminders page: add reminders (once notifications are allowed) and change each one. */
class ReminderViewModel(
    private val observe: ObserveRemindersUseCase,
    observeVows: ObserveVowsUseCase,
    private val save: SaveReminderUseCase,
    private val delete: DeleteReminderUseCase,
    private val controller: ReminderController,
) : ViewModel() {

    private val _state = MutableStateFlow(
        ReminderState(skipsKeptDays = controller.skipsKeptDays, limitsRepeats = controller.limitsRepeats),
    )
    val state: StateFlow<ReminderState> = _state.asStateFlow()

    /** One change at a time, so the saved reminders and the scheduled ones always match. */
    private val changes = Mutex()

    /** What to turn on once the user has answered the permission question. */
    private var waiting: Reminder? = null

    init {
        observe().onEach { list -> _state.update { it.copy(reminders = list) } }.launchIn(viewModelScope)
        observeVows().onEach { all ->
            _state.update { state -> state.copy(vows = all.filter { it.status == VowStatus.ACTIVE }) }
        }.launchIn(viewModelScope)
    }

    fun onIntent(intent: ReminderIntent) {
        when (intent) {
            is ReminderIntent.Add -> turnOn(Reminder(time = intent.time))
            is ReminderIntent.SetOn ->
                if (intent.on) turnOn(intent.reminder) else change(intent.reminder.id) { it.copy(isOn = false) }
            is ReminderIntent.SetTime -> change(intent.id) { it.startingAt(intent.time) }
            is ReminderIntent.ToggleDay -> change(intent.id) { it.toggled(intent.day) }
            is ReminderIntent.SetRepeat -> change(intent.id) { it.copy(repeat = intent.repeat) }
            is ReminderIntent.SetVow -> change(intent.id) { it.copy(vowId = intent.vowId) }
            is ReminderIntent.Delete -> remove(intent.id)
            ReminderIntent.PermissionAsked -> _state.update { it.copy(asksPermission = false) }
            ReminderIntent.PermissionAnswered -> onAnswered()
            ReminderIntent.Resumed -> viewModelScope.launch { checkAllowed() }
            ReminderIntent.MessageShown -> _state.update { it.copy(saveFailed = false) }
        }
    }

    private fun turnOn(reminder: Reminder) {
        viewModelScope.launch {
            if (checkAllowed()) {
                setOn(reminder, on = true)
            } else {
                waiting = reminder
                _state.update { it.copy(asksPermission = true) }
            }
        }
    }

    private fun onAnswered() {
        val reminder = waiting ?: return
        waiting = null
        viewModelScope.launch {
            val allowed = checkAllowed()
            _state.update { it.copy(wasRefused = !allowed) }
            // A new one is kept, turned off, so its time isn't lost.
            setOn(reminder, on = allowed)
        }
    }

    private fun setOn(reminder: Reminder, on: Boolean) =
        if (reminder.id == 0L) add(reminder.copy(isOn = on)) else change(reminder.id) { it.copy(isOn = on) }

    private suspend fun checkAllowed(): Boolean {
        val allowed = controller.isAllowed()
        _state.update { it.copy(isAllowed = allowed, wasRefused = it.wasRefused && !allowed) }
        return allowed
    }

    private fun add(reminder: Reminder) = oneAtATime {
        if (observe().first().size < MAX_REMINDERS) apply(reminder)
    }

    private fun change(id: Long, edit: (Reminder) -> Reminder) = oneAtATime {
        observe().first().find { it.reminder.id == id }?.let { apply(edit(it.reminder)) }
    }

    private fun remove(id: Long) = oneAtATime {
        when (delete(id)) {
            is Outcome.Success -> controller.cancel(id)
            is Outcome.Failure -> _state.update { it.copy(saveFailed = true) }
        }
    }

    private fun oneAtATime(block: suspend () -> Unit) {
        viewModelScope.launch {
            // Leaving the page must not stop between saving a reminder and scheduling it.
            withContext(NonCancellable) {
                changes.withLock {
                    // While the reminders can't be read, a change would wait for ever and hold up all later ones.
                    withTimeoutOrNull(TIME_LIMIT) { block() } ?: _state.update { it.copy(saveFailed = true) }
                }
            }
        }
    }

    private suspend fun apply(reminder: Reminder) {
        when (val saved = save(reminder)) {
            is Outcome.Success -> with(reminder.copy(id = saved.value)) {
                if (isOn) controller.schedule(this) else controller.cancel(id)
            }
            is Outcome.Failure -> _state.update { it.copy(saveFailed = true) }
        }
    }
}

/** For one change; it usually takes milliseconds. */
private val TIME_LIMIT = 5.seconds

private fun Reminder.toggled(day: DayOfWeek): Reminder {
    val changed = if (day in days) days - day else days + day
    return if (changed.isEmpty()) this else copy(days = changed)
}
