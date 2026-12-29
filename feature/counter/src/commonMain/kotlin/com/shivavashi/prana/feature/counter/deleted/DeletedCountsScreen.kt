package com.shivavashi.prana.feature.counter.deleted

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.Hint
import com.shivavashi.prana.designsystem.MessageEffect
import com.shivavashi.prana.designsystem.PageScaffold
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.designsystem.formatDay
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.common.message
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.count_row_amount_goal
import com.shivavashi.prana.feature.counter.generated.resources.deleted_intro
import com.shivavashi.prana.feature.counter.generated.resources.deleted_none
import com.shivavashi.prana.feature.counter.generated.resources.deleted_on
import com.shivavashi.prana.feature.counter.generated.resources.deleted_restore
import com.shivavashi.prana.feature.counter.generated.resources.deleted_restore_label
import com.shivavashi.prana.feature.counter.generated.resources.deleted_restored
import com.shivavashi.prana.feature.counter.generated.resources.deleted_title
import com.shivavashi.prana.feature.counter.generated.resources.deleted_unnamed
import com.shivavashi.prana.feature.counter.generated.resources.deleted_unnamed_hint
import com.shivavashi.prana.model.DeletedCount
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** The deleted counts, each with a button that brings it back. */
@Composable
fun DeletedCountsScreen(state: DeletedCountsState, onIntent: (DeletedCountsIntent) -> Unit, onBack: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    MessageEffect(state.error?.message, snackbar) { onIntent(DeletedCountsIntent.MessageShown) }
    LaunchedEffect(state.restored) {
        val title = state.restored ?: return@LaunchedEffect
        snackbar.showSnackbar(getString(Res.string.deleted_restored, title))
        onIntent(DeletedCountsIntent.MessageShown)
    }
    PageScaffold(title = stringResource(Res.string.deleted_title), onBack = onBack, snackbar = snackbar) {
        if (state.isLoading) return@PageScaffold
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize().testTag(TestTags.DELETED_LIST),
        ) {
            if (state.counts.isEmpty()) {
                item { Hint(stringResource(Res.string.deleted_none)) }
            } else {
                item { Hint(stringResource(Res.string.deleted_intro), Modifier.padding(bottom = 8.dp)) }
                items(state.counts, key = { it.count.id }) { DeletedCountRow(it, onIntent) }
            }
        }
    }
}

@Composable
fun DeletedCountRow(deleted: DeletedCount, onIntent: (DeletedCountsIntent) -> Unit) {
    val count = deleted.count
    val title =
        if (deleted.hasName) count.title else stringResource(Res.string.deleted_unnamed, formatDate(count.startedAt))
    val label = stringResource(Res.string.deleted_restore_label, title)
    Card(Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                val done = formatCount(count.done)
                val amount =
                    count.goal?.let { stringResource(Res.string.count_row_amount_goal, done, formatCount(it)) } ?: done
                val whenDeleted = deleted.deletedAt?.let { stringResource(Res.string.deleted_on, formatDate(it)) }
                    ?: stringResource(Res.string.deleted_unnamed_hint)
                Text(
                    "$amount · $whenDeleted",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = { onIntent(DeletedCountsIntent.Restore(count.id, title)) },
                modifier = Modifier.testTag(TestTags.RESTORE_COUNT).semantics { contentDescription = label },
            ) { Text(stringResource(Res.string.deleted_restore)) }
        }
    }
}

@Composable
fun formatDate(instant: Instant): String = formatDay(instant.toLocalDateTime(TimeZone.currentSystemDefault()).date)
