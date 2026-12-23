package com.shivavashi.prana.feature.sankalpa

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.CreateVowUseCase
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.model.MAX_VOW_ACTIONS
import com.shivavashi.prana.model.MAX_VOW_DAYS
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
    /** As typed: digits only, can be empty. */
    val length: String = VOW_LENGTHS.first().toString(),
    val intention: String = "",
    val restartOnMiss: Boolean = false,
    @Transient val isSaving: Boolean = false,
    @Transient val isSaved: Boolean = false,
    @Transient val hasError: Boolean = false,
) {
    val lengthDays: Int? get() = length.toIntOrNull()?.takeIf { it in 1..MAX_VOW_DAYS }
    val canAddAction: Boolean get() = actions.size < MAX_VOW_ACTIONS

    private val isFilledIn: Boolean
        get() = name.isNotBlank() && actions.any { it.isNotBlank() } && lengthDays != null
    val canBegin: Boolean get() = isFilledIn && !isSaving && !isSaved

    /** Null until everything is filled in. */
    fun toVow(startDay: LocalDate): Vow? {
        val days = lengthDays
        if (!isFilledIn || days == null) return null
        return Vow(
            id = 0,
            name = name,
            intention = intention,
            actions = actions,
            lengthDays = days,
            startDay = startDay,
            restartOnMiss = restartOnMiss,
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
    data object Begin : NewVowIntent
}

/** Making a vow. What was typed comes back after the system closed the app. */
class NewVowViewModel(
    private val create: CreateVowUseCase,
    private val today: TodayProvider,
    private val saved: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(saved.get<String>(FORM)?.let(Json::decodeFromString) ?: NewVowState())
    val state: StateFlow<NewVowState> = _state.asStateFlow()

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
        NewVowIntent.Begin -> this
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
        const val FORM = "form"
        const val MAX_NAME = 100
        const val MAX_LENGTH_DIGITS = 3
        const val MAX_INTENTION = 200
    }
}
