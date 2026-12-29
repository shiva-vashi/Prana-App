package com.shivavashi.prana.feature.counter.common

import com.shivavashi.prana.common.error.Outcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Starts [action], which saves something, and hands a failure to [onError]. */
internal fun CoroutineScope.launchWrite(onError: (UiError) -> Unit, action: suspend () -> Outcome<*>) {
    launch {
        val outcome = action()
        if (outcome is Outcome.Failure) onError(outcome.error.toUiError())
    }
}
