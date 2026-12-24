package com.shivavashi.prana.feature.counter.common

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.action_undo
import com.shivavashi.prana.feature.counter.generated.resources.count_reset_done
import com.shivavashi.prana.feature.counter.generated.resources.list_deleted
import com.shivavashi.prana.model.Count
import org.jetbrains.compose.resources.getString

/** The last change that a snackbar offers to undo, with the [count] as it was before. */
sealed interface Undoable {
    val count: Count

    data class Deleted(override val count: Count) : Undoable
    data class Reset(override val count: Count) : Undoable
}

/** Says what was done, with an Undo button. [onEnd] gets whether it was tapped. */
@Composable
internal fun UndoEffect(undoable: Undoable?, snackbar: SnackbarHostState, onEnd: (isUndone: Boolean) -> Unit) {
    LaunchedEffect(undoable) {
        val done = undoable ?: return@LaunchedEffect
        val message = when (done) {
            is Undoable.Deleted -> Res.string.list_deleted
            is Undoable.Reset -> Res.string.count_reset_done
        }
        val result = snackbar.showSnackbar(
            message = getString(message, done.count.title),
            actionLabel = getString(Res.string.action_undo),
            withDismissAction = true,
            // With a button it would otherwise stay until it is tapped, and hold back the messages after it.
            duration = SnackbarDuration.Long,
        )
        onEnd(result == SnackbarResult.ActionPerformed)
    }
}
