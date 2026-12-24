package com.shivavashi.prana.feature.sankalpa

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.CreateVowUseCase
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.model.MAX_VOW_ACTIONS
import com.shivavashi.prana.model.VOW_LENGTHS
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.typedDigits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.Json

@Serializable
data class NewVowState(
    val name: String = "",
    /** One for each field, at least one; empty ones are left out of the vow. */
    val actions: List<String> = listOf(""),
    /** In days, weeks or months. As typed: digits only, can be empty. */
    val length: String = VOW_LENGTHS.first().toString(),
    val intention: String = "",
    val restartOnMiss: Boolean = false,
    val terms: VowTerms = VowTerms(),
    @Transient val isSaving: Boolean = false,
    @Transient val isSaved: Boolean = false,
    @Transient val hasError: Boolean = false,
) {
    val lengthNumber: Int? get() = length.toIntOrNull()?.takeIf { it in 1..terms.choice.maxLength }
    val canAddAction: Boolean get() = actions.size < MAX_VOW_ACTIONS

    /** Everything is filled in and makes sense on this day; a last day can pass while the form is open. */
    fun canBegin(today: LocalDate): Boolean = !isSaving && !isSaved && toVow(today) != null

    /** Null until everything is filled in. */
    fun toVow(today: LocalDate): Vow? {
        val startDay = terms.startDay(today)
        val isByDate = terms.choice == RhythmChoice.DATE
        val vowLength = if (isByDate) terms.daysFrom(startDay) else lengthNumber
        val rhythm = terms.toRhythm()
        val isFilledIn = name.isNotBlank() && (terms.isNumber || actions.any { it.isNotBlank() })
        if (!isFilledIn || vowLength == null || rhythm == null) return null
        return Vow(
            id = 0,
            name = name,
            intention = intention,
            // A number has none.
            actions = if (terms.isNumber) emptyList() else actions,
            length = vowLength,
            startDay = startDay,
            // With a date there is nothing to start again.
            restartOnMiss = restartOnMiss && !isByDate,
            rhythm = rhythm,
        )
    }
}

sealed interface NewVowIntent {
    data class ChangeName(val text: String) : NewVowIntent
    data class ChangeAction(val index: Int, val text: String) : NewVowIntent
    data object AddAction : NewVowIntent
    data class RemoveAction(val index: Int) : NewVowIntent
    data class ChangeLength(val text: String) : NewVowIntent
    data class ChangeIntention(val text: String) : NewVowIntent
    data class SetRestartOnMiss(val on: Boolean) : NewVowIntent
    data class ChangeTerms(val terms: VowTerms) : NewVowIntent
    data object Begin : NewVowIntent
}

/** Making a vow. What was typed comes back after the system closed the app. */
class NewVowViewModel(
    private val create: CreateVowUseCase,
    currentDay: CurrentDay,
    private val saved: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(saved.get<String>(FORM)?.let(Json::decodeFromString) ?: NewVowState())
    val state: StateFlow<NewVowState> = _state.asStateFlow()

    /** Moves on at midnight, also while the form is open. */
    val today: StateFlow<LocalDate> = currentDay.day

    fun onIntent(intent: NewVowIntent) {
        if (intent == NewVowIntent.Begin) {
            begin()
        } else {
            saved[FORM] = Json.encodeToString(_state.updateAndGet { it.changedBy(intent) })
        }
    }

    private fun NewVowState.changedBy(intent: NewVowIntent): NewVowState = when (intent) {
        is NewVowIntent.ChangeName -> copy(name = intent.text.take(MAX_NAME))
        is NewVowIntent.ChangeAction ->
            copy(actions = actions.mapIndexed { i, old -> if (i == intent.index) intent.text.take(MAX_NAME) else old })
        NewVowIntent.AddAction -> if (canAddAction) copy(actions = actions + "") else this
        is NewVowIntent.RemoveAction ->
            copy(actions = actions.filterIndexed { i, _ -> i != intent.index }.ifEmpty { listOf("") })
        is NewVowIntent.ChangeLength -> copy(length = typedDigits(intent.text, MAX_LENGTH_DIGITS))
        is NewVowIntent.ChangeIntention -> copy(intention = intent.text.take(MAX_INTENTION))
        is NewVowIntent.SetRestartOnMiss -> copy(restartOnMiss = intent.on)
        is NewVowIntent.ChangeTerms -> withTerms(intent.terms)
        NewVowIntent.Begin -> this
    }

    private fun NewVowState.withTerms(new: VowTerms): NewVowState {
        val needsDay = new.choice == RhythmChoice.WEEK && new.weekdays.isEmpty()
        val isOtherChoice = new.choice != terms.choice
        return copy(
            terms = new.copy(
                weekdays = if (needsDay) setOf(new.startDay(today.value).dayOfWeek) else new.weekdays,
                monthDay = typedDigits(new.monthDay, MAX_MONTH_DAY_DIGITS),
                amount = typedDigits(new.amount, MAX_AMOUNT_DIGITS),
                unit = new.unit.take(MAX_NAME),
            ),
            // A number of days makes no sense as weeks.
            length = if (isOtherChoice) new.choice.lengths.firstOrNull()?.toString() ?: length else length,
        )
    }

    private fun begin() {
        val now = _state.value
        val vow = now.takeIf { it.canBegin(today.value) }?.toVow(today.value) ?: return
        _state.update { it.copy(isSaving = true, hasError = false) }
        viewModelScope.launch {
            val isSaved = create(vow) is Outcome.Success
            _state.update { it.copy(isSaving = false, isSaved = isSaved, hasError = !isSaved) }
        }
    }

    private companion object {
        const val FORM = "form"
        const val MAX_NAME = 100
        const val MAX_LENGTH_DIGITS = 3
        const val MAX_MONTH_DAY_DIGITS = 2

        /** Those of the largest target. */
        const val MAX_AMOUNT_DIGITS = 8
        const val MAX_INTENTION = 200
    }
}
