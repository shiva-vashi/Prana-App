package com.shivavashi.prana.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.flow.WhilePageIsOpen
import com.shivavashi.prana.domain.usecase.CompleteReachedCountsUseCase
import com.shivavashi.prana.domain.usecase.ObserveTodayUseCase
import com.shivavashi.prana.domain.usecase.Today
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Today's practice for the Home page; an empty [Today] until it is read. */
class HomeViewModel(observe: ObserveTodayUseCase, private val completeReached: CompleteReachedCountsUseCase) :
    ViewModel() {
    val today: StateFlow<Today> = observe().stateIn(viewModelScope, WhilePageIsOpen, Today())

    /** Locks the counts that reached their goal. One that can't be saved is tried again on the next visit. */
    fun lockReachedCounts() {
        viewModelScope.launch { completeReached() }
    }
}
