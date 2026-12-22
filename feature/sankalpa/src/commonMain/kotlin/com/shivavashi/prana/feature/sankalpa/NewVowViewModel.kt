package com.shivavashi.prana.feature.sankalpa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.CreateVowUseCase
import com.shivavashi.prana.domain.usecase.ObserveGroupProgressUseCase
import com.shivavashi.prana.domain.usecase.ObserveSortedCountsUseCase
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.GroupProgress
import com.shivavashi.prana.model.MALA_BEADS
import com.shivavashi.prana.model.MAX_VOW_AMOUNT
import com.shivavashi.prana.model.MAX_VOW_DAYS
import com.shivavashi.prana.model.VOW_LENGTHS
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.japaLeft
import com.shivavashi.prana.model.locksBeforeVowEnds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

data class NewVowState(
    /** Counts that can still be counted, in the list's order. */
    val counts: List<Count> = emptyList(),
    val countId: Long? = null,
    /** Groups with at least one count that can still be counted, by name. */
    val groups: List<GroupProgress> = emptyList(),
    /** Set instead of [countId] when a group is chosen. */
    val groupId: Long? = null,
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
    val group: CountGroup? get() = groups.find { it.group.id == groupId }?.group

    /** What can still be counted for the vow; empty until something is chosen. */
    private val chosen: List<Count>
        get() = count?.let(::listOf)
            ?: groups.find { it.group.id == groupId }?.counts?.filterNot { it.isCompleted }.orEmpty()

    /** Null if there is no limit. */
    val japaLeft: Long? get() = japaLeft(chosen)
    val dailyAmount: Int? get() = amount.toIntOrNull()?.takeIf { it in 1..MAX_VOW_AMOUNT }
    val lengthDays: Int? get() = length.toIntOrNull()?.takeIf { it in 1..MAX_VOW_DAYS }

    /** The count, or every count of the group, would lock at its goal before the vow is over. */
    val isGoalTooSmall: Boolean
        get() {
            val amount = dailyAmount
            val days = lengthDays
            if (chosen.isEmpty() || amount == null || days == null) return false
            return locksBeforeVowEnds(chosen, amount, days)
        }

    private val isFilledIn: Boolean get() = chosen.isNotEmpty() && dailyAmount != null && lengthDays != null
    val canBegin: Boolean get() = isFilledIn && !isGoalTooSmall && !isSaving && !isSaved

    /** Null until everything is filled in. */
    fun toVow(startDay: LocalDate): Vow? {
        val title = group?.name ?: count?.title
        val amount = dailyAmount
        val days = lengthDays
        if (title == null || amount == null || days == null) return null
        return Vow(
            id = 0,
            countId = count?.id ?: 0,
            countTitle = title,
            intention = intention,
            dailyAmount = amount,
            lengthDays = days,
            startDay = startDay,
            restartOnMiss = restartOnMiss,
            groupId = groupId,
        )
    }
}

sealed interface NewVowIntent {
    data class ChooseCount(val id: Long) : NewVowIntent
    data class ChooseGroup(val id: Long) : NewVowIntent
    data class ChangeAmount(val text: String) : NewVowIntent
    data class ChangeLength(val text: String) : NewVowIntent
    data class ChangeIntention(val text: String) : NewVowIntent
    data class SetRestartOnMiss(val on: Boolean) : NewVowIntent
    data object Begin : NewVowIntent
}

class NewVowViewModel(
    observeCounts: ObserveSortedCountsUseCase,
    observeGroups: ObserveGroupProgressUseCase,
    private val create: CreateVowUseCase,
    private val today: TodayProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(NewVowState())
    val state: StateFlow<NewVowState> = _state.asStateFlow()

    init {
        combine(observeCounts(), observeGroups(), ::Pair)
            .onEach { (counts, groups) ->
                val open = counts.filterNot { it.isCompleted }
                _state.update {
                    val only = open.singleOrNull()?.id.takeIf { _ -> it.groupId == null }
                    it.copy(
                        counts = open,
                        countId = it.countId ?: only,
                        groups = groups
                            .filter { group -> group.counts.any { count -> !count.isCompleted } }
                            .sortedBy { group -> group.group.name.lowercase() },
                        isLoading = false,
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: NewVowIntent) {
        when (intent) {
            is NewVowIntent.ChooseCount -> _state.update { it.copy(countId = intent.id, groupId = null) }
            is NewVowIntent.ChooseGroup -> _state.update { it.copy(countId = null, groupId = intent.id) }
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
