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

data class NewVowState(
    /** Counts that can still be counted, in the list's order. */
    val counts: List<Count> = emptyList(),
    val countId: Long? = null,
    /** As typed: digits only, can be empty. */
    val amount: String = MALA_BEADS.toString(),
    val lengthDays: Int = VOW_LENGTHS.first(),
    val intention: String = "",
    val restartOnMiss: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val hasError: Boolean = false,
) {
    val count: Count? get() = counts.find { it.id == countId }
    val dailyAmount: Int? get() = amount.toIntOrNull()?.takeIf { it in 1..MAX_VOW_AMOUNT }

    /** The count would lock at its goal before the vow is over. */
    val isGoalTooSmall: Boolean
        get() {
            val chosen = count ?: return false
            return dailyAmount?.let { locksBeforeVowEnds(chosen, it, lengthDays) } ?: false
        }

    val canBegin: Boolean get() = count != null && dailyAmount != null && !isGoalTooSmall && !isSaving && !isSaved
}

sealed interface NewVowIntent {
    data class ChooseCount(val id: Long) : NewVowIntent
    data class ChangeAmount(val text: String) : NewVowIntent
    data class ChooseLength(val days: Int) : NewVowIntent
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
            is NewVowIntent.ChooseLength -> _state.update { it.copy(lengthDays = intent.days) }
            is NewVowIntent.ChangeIntention ->
                _state.update { it.copy(intention = intent.text.take(MAX_INTENTION)) }
            is NewVowIntent.SetRestartOnMiss -> _state.update { it.copy(restartOnMiss = intent.on) }
            NewVowIntent.Begin -> begin()
        }
    }

    private fun begin() {
        val now = _state.value
        val count = now.count
        val amount = now.dailyAmount
        if (!now.canBegin || count == null || amount == null) return
        val vow = Vow(
            id = 0,
            countId = count.id,
            countTitle = count.title,
            intention = now.intention,
            dailyAmount = amount,
            lengthDays = now.lengthDays,
            startDay = today.today(),
            restartOnMiss = now.restartOnMiss,
        )
        _state.update { it.copy(isSaving = true, hasError = false) }
        viewModelScope.launch {
            val isSaved = create(vow) is Outcome.Success
            _state.update { it.copy(isSaving = false, isSaved = isSaved, hasError = !isSaved) }
        }
    }

    private companion object {
        const val MAX_AMOUNT_DIGITS = 6
        const val MAX_INTENTION = 200
    }
}
