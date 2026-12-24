package com.shivavashi.prana.feature.sankalpa

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.shivavashi.prana.designsystem.MessageEffect
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.action_undo
import com.shivavashi.prana.feature.sankalpa.generated.resources.error_storage
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_end_done
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_removed
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_removed_completed
import com.shivavashi.prana.model.VowStatus
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/** Shows the page's messages in [snackbar], and offers to bring an ended or removed vow back. */
@Composable
internal fun SankalpaMessages(state: SankalpaState, snackbar: SnackbarHostState, onIntent: (SankalpaIntent) -> Unit) {
    LaunchedEffect(state.undo) {
        val undo = state.undo ?: return@LaunchedEffect
        // A new one replaces the last.
        snackbar.currentSnackbarData?.dismiss()
        val result = snackbar.showSnackbar(
            message = getString(undo.message()),
            actionLabel = getString(Res.string.action_undo),
            withDismissAction = true,
            // With a button it would otherwise stay until it is tapped.
            duration = SnackbarDuration.Long,
        )
        onIntent(if (result == SnackbarResult.ActionPerformed) SankalpaIntent.Undo else SankalpaIntent.ClearUndo)
    }
    MessageEffect(Res.string.error_storage.takeIf { state.hasError }, snackbar) {
        onIntent(SankalpaIntent.DismissError)
    }
}

private fun VowUndo.message(): StringResource = when {
    !isRemoved -> Res.string.vow_end_done
    before.status == VowStatus.COMPLETED -> Res.string.vow_removed_completed
    else -> Res.string.vow_removed
}
