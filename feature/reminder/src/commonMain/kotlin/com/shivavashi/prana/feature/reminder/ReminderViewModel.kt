package com.shivavashi.prana.feature.reminder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.flow.WhilePageIsOpen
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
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
    /** See [ReminderController.isExact]. */
    val isExact: Boolean = true,
    /** The user wants a reminder on: the page must ask for the notification permission. */
    val asksPermission: Boolean = false,
    /** The user refused the permission when turning a reminder on. */
    val wasRefused: Boolean = false,
    /** The open reminder, with changes that aren't saved yet. Its switch isn't followed: that is saved at once. */
    val draft: Reminder? = null,
    /** The reminder that was just removed and can be brought back. */
    val removed: Reminder? = null,
    val message: ReminderMessage? = null,
) {
    /** The open reminder has changes to save or cancel. */
    val isChanged: Boolean
        get() {
            val saved = reminders.orEmpty().find { it.reminder.id == draft?.id }?.reminder ?: return false
            return draft?.copy(isOn = saved.isOn) != saved
        }
    val canAdd: Boolean get() = reminders != null && reminders.size < MAX_REMINDERS
    val isAnyOn: Boolean get() = reminders.orEmpty().any { it.isActive }
}

/** What the page says at its bottom. */
enum class ReminderMessage { SAVE_FAILED, LIMIT, UNSAVED }

sealed interface ReminderIntent {
    /** A new one, on every day. It opens, to choose more. */
    data class Add(val time: LocalTime) : ReminderIntent
    data class SetOn(val reminder: Reminder, val on: Boolean) : ReminderIntent

    /** What is done with the open reminder. Its changes are saved with [Save]. */
    sealed interface Edit : ReminderIntent

    /** Opens a reminder, or closes it if it is open. Not while there are changes to save. */
    data class Toggle(val reminder: Reminder) : Edit
    data class SetTime(val time: LocalTime) : Edit

    /** Adds or removes [day]; the last one can't be removed. */
    data class ToggleDay(val day: DayOfWeek) : Edit
    data class SetRepeat(val repeat: ReminderRepeat?) : Edit
    data class SetVow(val vowId: Long?) : Edit
    data object Save : Edit
    data object Cancel : Edit

    data class Delete(val id: Long) : ReminderIntent

    /** Brings the removed one back. */
    data object Undo : ReminderIntent

    /** It can't be brought back any more. */
    data object ClearUndo : ReminderIntent

    /** The page has started asking for the permission. */
    data object PermissionAsked : ReminderIntent
    data object PermissionAnswered : ReminderIntent
    data object OpenExactSettings : ReminderIntent

    /** The page is on screen again; the permissions may have changed in settings. */
    data object Resumed : ReminderIntent
    data class Say(val message: ReminderMessage) : ReminderIntent
    data object MessageShown : ReminderIntent
}

/**
 * The Reminders page: add reminders (once notifications are allowed) and change each one, which is saved when the
 * user says so. It only saves them; the platform's [ReminderController] follows what is saved and shows them.
 */
class ReminderViewModel(
    private val observe: ObserveRemindersUseCase,
    observeVows: ObserveVowsUseCase,
    private val save: SaveReminderUseCase,
    private val delete: DeleteReminderUseCase,
    private val controller: ReminderController,
) : ViewModel() {

    /** All but the reminders and sankalpas, which are stored. */
    private val local = MutableStateFlow(
        ReminderState(skipsKeptDays = controller.skipsKeptDays, limitsRepeats = controller.limitsRepeats),
    )

    val state: StateFlow<ReminderState> = combine(observe(), observeVows(), local) { reminders, vows, local ->
        local.copy(reminders = reminders, vows = vows.filter { it.status == VowStatus.ACTIVE })
    }.stateIn(viewModelScope, WhilePageIsOpen, local.value)

    /** One change at a time, so each starts from what the one before it saved. */
    private val changes = Mutex()

    /** What to turn on once the user has answered the permission question. */
    private var waiting: Reminder? = null

    fun onIntent(intent: ReminderIntent) {
        when (intent) {
            is ReminderIntent.Add -> turnOn(Reminder(time = intent.time))
            is ReminderIntent.SetOn ->
                if (intent.on) turnOn(intent.reminder) else change(intent.reminder.id) { it.copy(isOn = false) }
            is ReminderIntent.Edit -> onEdit(intent)
            is ReminderIntent.Delete -> remove(intent.id)
            ReminderIntent.Undo -> bringBack()
            ReminderIntent.ClearUndo -> local.update { it.copy(removed = null) }
            ReminderIntent.PermissionAsked -> local.update { it.copy(asksPermission = false) }
            ReminderIntent.PermissionAnswered -> onAnswered()
            ReminderIntent.OpenExactSettings -> controller.openExactSettings()
            ReminderIntent.Resumed -> viewModelScope.launch { checkAllowed() }
            is ReminderIntent.Say -> say(intent.message)
            ReminderIntent.MessageShown -> local.update { it.copy(message = null) }
        }
    }

    private fun onEdit(intent: ReminderIntent.Edit) {
        when (intent) {
            is ReminderIntent.Toggle -> toggle(intent.reminder)
            is ReminderIntent.SetTime -> edit { it.startingAt(intent.time) }
            is ReminderIntent.ToggleDay -> edit { it.toggled(intent.day) }
            is ReminderIntent.SetRepeat -> edit { it.copy(repeat = intent.repeat) }
            is ReminderIntent.SetVow -> edit { it.copy(vowId = intent.vowId) }
            ReminderIntent.Save -> saveDraft()
            ReminderIntent.Cancel -> local.update { it.copy(draft = null) }
        }
    }

    private fun toggle(reminder: Reminder) {
        if (state.value.isChanged) return say(ReminderMessage.UNSAVED)
        local.update { it.copy(draft = reminder.takeIf { _ -> it.draft?.id != reminder.id }) }
    }

    private fun edit(change: (Reminder) -> Reminder) = local.update { it.copy(draft = it.draft?.let(change)) }

    private fun saveDraft() {
        val draft = local.value.draft ?: return
        change(draft.id, onSaved = { local.update { it.copy(draft = null) } }) { draft.copy(isOn = it.isOn) }
    }

    private fun say(message: ReminderMessage) = local.update { it.copy(message = message) }

    private fun turnOn(reminder: Reminder) {
        viewModelScope.launch {
            if (checkAllowed()) {
                setOn(reminder, on = true)
            } else {
                waiting = reminder
                local.update { it.copy(asksPermission = true) }
            }
        }
    }

    private fun onAnswered() {
        val reminder = waiting ?: return
        waiting = null
        viewModelScope.launch {
            val allowed = checkAllowed()
            local.update { it.copy(wasRefused = !allowed) }
            // A new one is kept, turned off, so its time isn't lost.
            setOn(reminder, on = allowed)
        }
    }

    private fun setOn(reminder: Reminder, on: Boolean) =
        if (reminder.id == 0L) add(reminder.copy(isOn = on)) else change(reminder.id) { it.copy(isOn = on) }

    private suspend fun checkAllowed(): Boolean {
        val allowed = controller.isAllowed()
        local.update {
            it.copy(
                isAllowed = allowed,
                isExact = controller.isExact(),
                wasRefused = it.wasRefused && !allowed,
            )
        }
        return allowed
    }

    private fun add(reminder: Reminder) = oneAtATime {
        if (observe().first().size < MAX_REMINDERS) {
            // The new one can take the removed one's place, so that one can't come back any more.
            apply(reminder) { id -> local.update { it.copy(draft = reminder.copy(id = id), removed = null) } }
        }
    }

    private fun change(id: Long, onSaved: () -> Unit = {}, edit: (Reminder) -> Reminder) = oneAtATime {
        find(id)?.let { apply(edit(it)) { onSaved() } }
    }

    private fun remove(id: Long) = oneAtATime {
        val removed = find(id)
        if (delete(id) is Outcome.Failure) {
            say(ReminderMessage.SAVE_FAILED)
        } else {
            local.update { it.copy(removed = removed, draft = it.draft?.takeIf { draft -> draft.id != id }) }
        }
    }

    private fun bringBack() {
        val removed = local.value.removed ?: return
        local.update { it.copy(removed = null) }
        oneAtATime { apply(removed.copy(id = 0)) }
    }

    private suspend fun find(id: Long): Reminder? = observe().first().find { it.reminder.id == id }?.reminder

    private fun oneAtATime(block: suspend () -> Unit) {
        viewModelScope.launch {
            // Leaving the page must not drop a change that is waiting for the one before it.
            withContext(NonCancellable) {
                changes.withLock {
                    // While the reminders can't be read, a change would wait for ever and hold up all later ones.
                    withTimeoutOrNull(TIME_LIMIT) { block() } ?: say(ReminderMessage.SAVE_FAILED)
                }
            }
        }
    }

    private suspend fun apply(reminder: Reminder, onSaved: (id: Long) -> Unit = {}) =
        when (val result = save(reminder)) {
            is Outcome.Success -> onSaved(result.value)
            is Outcome.Failure -> say(ReminderMessage.SAVE_FAILED)
        }
}

/** For one change; it usually takes milliseconds. */
private val TIME_LIMIT = 5.seconds

private fun Reminder.toggled(day: DayOfWeek): Reminder {
    val changed = if (day in days) days - day else days + day
    return if (changed.isEmpty()) this else copy(days = changed)
}
