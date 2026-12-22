package com.shivavashi.prana.common.flow

import kotlinx.coroutines.flow.SharingStarted

/**
 * How a ViewModel shares its state with `stateIn`: the work goes on while the page is on screen and for 5
 * seconds after, so turning the phone doesn't start it again.
 */
val WhilePageIsOpen: SharingStarted = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000)
