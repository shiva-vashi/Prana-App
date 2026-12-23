package com.shivavashi.prana.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.flow.WhilePageIsOpen
import com.shivavashi.prana.domain.usecase.ObserveTodayUseCase
import com.shivavashi.prana.domain.usecase.Today
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Today's practice for the Home page; an empty [Today] until it is read. */
class HomeViewModel(observe: ObserveTodayUseCase) : ViewModel() {
    val today: StateFlow<Today> = observe().stateIn(viewModelScope, WhilePageIsOpen, Today())
}
