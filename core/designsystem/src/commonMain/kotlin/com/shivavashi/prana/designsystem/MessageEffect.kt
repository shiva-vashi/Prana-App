package com.shivavashi.prana.designsystem

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/**
 * Shows [message], if there is one, in [snackbar]. [onShown] is called when it is gone again and must clear it:
 * clearing it earlier would take the snackbar away.
 */
@Composable
fun MessageEffect(message: StringResource?, snackbar: SnackbarHostState, onShown: () -> Unit) {
    val shown by rememberUpdatedState(onShown)
    LaunchedEffect(message, snackbar) {
        if (message == null) return@LaunchedEffect
        snackbar.showSnackbar(getString(message))
        shown()
    }
}
