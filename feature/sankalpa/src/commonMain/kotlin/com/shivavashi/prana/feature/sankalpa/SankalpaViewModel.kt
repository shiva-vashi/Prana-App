package com.shivavashi.prana.feature.sankalpa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.flow.WhilePageIsOpen
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.domain.usecase.DeleteVowUseCase
import com.shivavashi.prana.domain.usecase.EndVowUseCase
import com.shivavashi.prana.domain.usecase.ObserveVowsUseCase
import com.shivavashi.prana.domain.usecase.RestoreVowUseCase
import com.shivavashi.prana.domain.usecase.SetVowActionDoneUseCase
import com.shivavashi.prana.domain.usecase.SetVowAmountUseCase
import com.shivavashi.prana.domain.usecase.SettleVowsUseCase
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowProgress
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.vowProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** An active vow and how far it is. */
data class ActiveVow(val vow: Vow, val progress: VowProgress, val today: LocalDate)

/** A vow that was just ended or removed, as it was [before]. */
data class VowUndo(val before: Vow, val isRemoved: Boolean)

data class SankalpaState(
    val active: List<ActiveVow> = emptyList(),
    /** Completed and ended vows, newest first. */
    val closed: List<Vow> = emptyList(),
    val isLoading: Boolean = true,
    /** What can be brought back. */
    val undo: VowUndo? = null,
    val hasError: Boolean = false,
)

sealed interface SankalpaIntent {
    /** The page came to the front: a vow may have finished. */
    data object Shown : SankalpaIntent

    /** Ticks or unticks the action at [position] on [day]. */
    data class SetDone(val vow: Vow, val day: LocalDate, val position: Int, val isDone: Boolean) : SankalpaIntent

    /** Makes [amount] what was added on [day] towards the vow's number. */
    data class SetAmount(val vow: Vow, val day: LocalDate, val amount: Int) : SankalpaIntent

    /** Only an active vow that has started can be ended. */
    data class End(val vowId: Long) : SankalpaIntent

    /** Only a vow that is closed or hasn't started can be removed. */
    data class Remove(val vowId: Long) : SankalpaIntent

    /** Brings the ended or removed one back. */
    data object Undo : SankalpaIntent

    /** It can't be brought back any more. */
    data object ClearUndo : SankalpaIntent
    data object DismissError : SankalpaIntent
}

class SankalpaViewModel(
    private val observe: ObserveVowsUseCase,
    private val setDone: SetVowActionDoneUseCase,
    private val setAmount: SetVowAmountUseCase,
    private val settle: SettleVowsUseCase,
    private val end: EndVowUseCase,
    private val delete: DeleteVowUseCase,
    private val restore: RestoreVowUseCase,
    private val currentDay: CurrentDay,
) : ViewModel() {

    private val hasError = MutableStateFlow(false)
    private val undo = MutableStateFlow<VowUndo?>(null)

    val state: StateFlow<SankalpaState> = combine(
        observe(),
        currentDay.day,
        undo,
        hasError,
    ) { vows, today, undo, error ->
        val (active, closed) = vows.partition { it.status == VowStatus.ACTIVE }
        SankalpaState(
            active = active.map { ActiveVow(it, vowProgress(it, today), today) },
            closed = closed,
            isLoading = false,
            undo = undo,
            hasError = error,
        )
    }.stateIn(viewModelScope, WhilePageIsOpen, SankalpaState())

    fun onIntent(intent: SankalpaIntent) {
        when (intent) {
            SankalpaIntent.Shown -> viewModelScope.launch { settle() }
            is SankalpaIntent.SetDone -> write {
                setDone(intent.vow, intent.day, intent.position, intent.isDone)
            }
            is SankalpaIntent.SetAmount -> write { setAmount(intent.vow, intent.day, intent.amount) }
            is SankalpaIntent.End -> close(intent.vowId, isRemoved = false) { end(it) }
            is SankalpaIntent.Remove -> close(intent.vowId, isRemoved = true) { delete(it.id) }
            SankalpaIntent.Undo -> bringBack()
            SankalpaIntent.ClearUndo -> undo.value = null
            SankalpaIntent.DismissError -> hasError.value = false
        }
    }

    /** Ends or removes the vow with [action], and keeps how it was for Undo. A second tap finds nothing to do. */
    private fun close(vowId: Long, isRemoved: Boolean, action: suspend (Vow) -> Outcome<Unit>) = write {
        val before = observe().first().find { it.id == vowId && it.canBeEnded() != isRemoved }
            ?: return@write Outcome.Success(Unit)
        action(before).also { if (it is Outcome.Success) undo.value = VowUndo(before, isRemoved) }
    }

    private fun Vow.canBeEnded() = status == VowStatus.ACTIVE && hasStarted(currentDay.day.value)

    private fun bringBack() {
        val before = undo.value?.before ?: return
        undo.value = null
        write { restore(before) }
    }

    private fun write(block: suspend () -> Outcome<Unit>) {
        viewModelScope.launch { if (block() is Outcome.Failure) hasError.value = true }
    }
}
