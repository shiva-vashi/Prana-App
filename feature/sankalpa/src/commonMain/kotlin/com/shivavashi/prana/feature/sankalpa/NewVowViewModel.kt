package com.shivavashi.prana.feature.sankalpa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.CreateVowUseCase
import com.shivavashi.prana.domain.usecase.ObserveSortedCountsUseCase
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.MALA_BEADS
import com.shivavashi.prana.model.MAX_VOW_AMOUNT
import com.shivavashi.prana.model.MAX_VOW_DAYS
import com.shivavashi.prana.model.VOW_LENGTHS
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.locksBeforeVowEnds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

data class NewVowState(
    /** Counts that can still be counted, in the list's order. */
    val counts: List<Count> = emptyList(),
    val countId: Long? = null,
    /** As typed: digits only, can be empty. */
    val amount: String = MALA_BEADS.toString(),
    /** As typed: digits only, can be empty. */
    val length: String = VOW_LENGTHS.first().toString(),
    val intention: String = "",
    val restartOnMiss: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val hasError: Boolean = false,
) {
    val count: Count? get() = counts.find { it.id == countId }
    val dailyAmount: Int? get() = amount.toIntOrNull()?.takeIf { it in 1..MAX_VOW_AMOUNT }
    val lengthDays: Int? get() = length.toIntOrNull()?.takeIf { it in 1..MAX_VOW_DAYS }

    /** The count would lock at its goal before the vow is over. */
    val isGoalTooSmall: Boolean
        get() {
            val chosen = count ?: return false
            val amount = dailyAmount ?: return false
            return lengthDays?.let { locksBeforeVowEnds(chosen, amount, it) } ?: false
        }

    private val isFilledIn: Boolean get() = count != null && dailyAmount != null && lengthDays != null
    val canBegin: Boolean get() = isFilledIn && !isGoalTooSmall && !isSaving && !isSaved

    /** Null until everything is filled in. */
    fun toVow(startDay: LocalDate): Vow? {
        val chosen = count
        val amount = dailyAmount
        val days = lengthDays
        if (chosen == null || amount == null || days == null) return null
        return Vow(
            id = 0,
            countId = chosen.id,
            countTitle = chosen.title,
            intention = intention,
            dailyAmount = amount,
            lengthDays = days,
            startDay = startDay,
            restartOnMiss = restartOnMiss,
        )
    }
}

sealed interface NewVowIntent {
    data class ChooseCount(val id: Long) : NewVowIntent
    data class ChangeAmount(val text: String) : NewVowIntent
    data class ChangeLength(val text: String) : NewVowIntent
    data class ChangeIntention(val text: String) : NewVowIntent
    data class SetRestartOnMiss(val on: Boolean) : NewVowIntent
    data object Begin : NewVowIntent
}

class NewVowViewModel(
    observeCounts: ObserveSortedCountsUseCase,
    private val create: CreateVowUseCase,
    private val today: TodayProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(NewVowState())
    val state: StateFlow<NewVowState> = _state.asStateFlow()

    init {
        observeCounts()
            .onEach { all ->
                val open = all.filterNot { it.isCompleted }
                _state.update {
                    it.copy(counts = open, countId = it.countId ?: open.singleOrNull()?.id, isLoading = false)
                }
            }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: NewVowIntent) {
        when (intent) {
            is NewVowIntent.ChooseCount -> _state.update { it.copy(countId = intent.id) }
            is NewVowIntent.ChangeAmount ->
                _state.update { it.copy(amount = intent.text.filter(Char::isDigit).take(MAX_AMOUNT_DIGITS)) }
            is NewVowIntent.ChangeLength ->
                _state.update { it.copy(length = intent.text.filter(Char::isDigit).take(MAX_LENGTH_DIGITS)) }
            is NewVowIntent.ChangeIntention ->
                _state.update { it.copy(intention = intent.text.take(MAX_INTENTION)) }
            is NewVowIntent.SetRestartOnMiss -> _state.update { it.copy(restartOnMiss = intent.on) }
            NewVowIntent.Begin -> begin()
        }
    }

    private fun begin() {
        val now = _state.value
        val vow = now.takeIf { it.canBegin }?.toVow(today.today()) ?: return
        _state.update { it.copy(isSaving = true, hasError = false) }
        viewModelScope.launch {
            val isSaved = create(vow) is Outcome.Success
            _state.update { it.copy(isSaving = false, isSaved = isSaved, hasError = !isSaved) }
        }
    }

    private companion object {
        const val MAX_AMOUNT_DIGITS = 6
        const val MAX_LENGTH_DIGITS = 3
        const val MAX_INTENTION = 200
    }
}
