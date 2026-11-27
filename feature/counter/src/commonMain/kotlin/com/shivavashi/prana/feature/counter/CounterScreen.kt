package com.shivavashi.prana.feature.counter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Stateless counter screen (Section 7): renders [CounterState] and emits
 * [CounterIntent]s. No ViewModel, no business logic here.
 */
@Composable
fun CounterScreen(state: CounterState, onIntent: (CounterIntent) -> Unit, modifier: Modifier = Modifier) {
    Scaffold(modifier = modifier) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
        ) {
            Text(
                text = "Japa",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = state.todayCount.toString(),
                style = MaterialTheme.typography.displayLarge,
                modifier = Modifier.testTag(TestTags.COUNT),
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { onIntent(CounterIntent.Increment) },
                modifier = Modifier.fillMaxWidth().testTag(TestTags.INCREMENT),
            ) {
                Text("Chant")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { onIntent(CounterIntent.Reset) },
                modifier = Modifier.fillMaxWidth().testTag(TestTags.RESET),
            ) {
                Text("Reset")
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = "History",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(modifier = Modifier.fillMaxWidth().testTag(TestTags.HISTORY)) {
                items(state.history) { session ->
                    Text(
                        text = "${session.date}  —  ${session.count}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    )
                }
            }
        }

        if (state.showResetConfirm) {
            AlertDialog(
                onDismissRequest = { onIntent(CounterIntent.DismissReset) },
                title = { Text("Reset today's count?") },
                text = { Text("This sets today's japa count back to zero.") },
                confirmButton = {
                    TextButton(
                        onClick = { onIntent(CounterIntent.ConfirmReset) },
                        modifier = Modifier.testTag(TestTags.CONFIRM_RESET),
                    ) {
                        Text("Reset")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onIntent(CounterIntent.DismissReset) }) {
                        Text("Cancel")
                    }
                },
            )
        }

        state.error?.let { error ->
            val message = when (error) {
                UiError.Storage -> "Couldn't save — please try again."
                UiError.Unknown -> "Something went wrong."
            }
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(16.dp).testTag(TestTags.ERROR),
            )
        }
    }
}

/** Stable tags for UI tests. */
object TestTags {
    const val COUNT = "counter_count"
    const val INCREMENT = "counter_increment"
    const val RESET = "counter_reset"
    const val CONFIRM_RESET = "counter_confirm_reset"
    const val HISTORY = "counter_history"
    const val ERROR = "counter_error"
}
