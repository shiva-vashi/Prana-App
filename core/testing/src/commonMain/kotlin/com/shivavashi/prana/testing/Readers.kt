package com.shivavashi.prana.testing

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart

/** Counts who is collecting the flows given to [count], to tell whether a page that isn't open still reads. */
class Readers {
    var now = 0
        private set

    fun <T> count(flow: Flow<T>): Flow<T> = flow.onStart { now++ }.onCompletion { now-- }
}
