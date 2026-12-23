package com.shivavashi.prana.common.flow

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn

/**
 * How a ViewModel shares its state with `stateIn`: the work goes on while the page is on screen and for 5
 * seconds after, so turning the phone doesn't start it again.
 */
val WhilePageIsOpen: SharingStarted = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000)

/**
 * This state for the page, with [updates] collected only [WhilePageIsOpen]. For a ViewModel whose next state depends on
 * the one before, so that [updates] change this state themselves; elsewhere a plain `combine` with `stateIn` is enough.
 * The ViewModel reads and changes this state, which is right without a page too; the result can be older then.
 */
fun <T> MutableStateFlow<T>.whilePageIsOpen(scope: CoroutineScope, updates: Flow<*>): StateFlow<T> =
    merge(this, flow<T> { updates.collect {} }).stateIn(scope, WhilePageIsOpen, value)
