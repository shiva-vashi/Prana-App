package com.shivavashi.prana.feature.sankalpa

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.PageScaffold
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.PrimaryButton
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_empty
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_new
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_past
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_title
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** Stable tags for UI tests. */
object SankalpaTags {
    const val LIST = "sankalpa_list"
    const val NEW = "sankalpa_new"
    const val NEW_FIRST = "sankalpa_new_first"

    // Followed by the vow's id.
    const val VOW_PREFIX = "sankalpa_vow_"
    const val HEADER_PREFIX = "sankalpa_header_"
    const val YESTERDAY_PREFIX = "sankalpa_yesterday_"
    const val END_PREFIX = "sankalpa_end_"
    const val SHARE_PREFIX = "sankalpa_share_"
    const val REMOVE_PREFIX = "sankalpa_remove_"

    /** The checkbox of the action at [position] on [day]. */
    fun tick(vowId: Long, day: LocalDate, position: Int) = "sankalpa_tick_${vowId}_${day}_$position"

    // The new sankalpa page.
    const val FORM = "sankalpa_form"
    const val NAME = "sankalpa_name"

    // Followed by the field's index.
    const val ACTION_PREFIX = "sankalpa_action_"
    const val ADD_ACTION = "sankalpa_add_action"
    const val LENGTH_PREFIX = "sankalpa_length_"
    const val LENGTH = "sankalpa_length"
    const val INTENTION = "sankalpa_intention"
    const val RESTART = "sankalpa_restart"
    const val BEGIN = "sankalpa_begin"
}

/** Active vows first, then completed and ended ones. */
@Composable
fun SankalpaScreen(
    state: SankalpaState,
    onIntent: (SankalpaIntent) -> Unit,
    onNewVow: () -> Unit,
    onBack: () -> Unit,
    /** The vow to scroll to at first. */
    shownVowId: Long? = null,
) {
    val list = rememberLazyListState()
    ScrollOnce(list, state.active.indexOfFirst { it.vow.id == shownVowId })
    val snackbar = remember { SnackbarHostState() }
    SankalpaMessages(state, snackbar, onIntent)
    PageScaffold(
        title = stringResource(Res.string.sankalpa_title),
        onBack = onBack,
        snackbar = snackbar,
        actions = { NewButton(onNewVow) },
    ) {
        LazyColumn(
            state = list,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            modifier = Modifier.fillMaxSize().testTag(SankalpaTags.LIST),
        ) {
            if (!state.isLoading && state.active.isEmpty()) {
                item {
                    if (state.closed.isEmpty()) {
                        NoVows(onNewVow)
                    } else {
                        Text(stringResource(Res.string.sankalpa_empty), Modifier.padding(vertical = 16.dp))
                    }
                }
            }
            items(state.active, key = { it.vow.id }) { ActiveVowCard(it, onIntent) }
            if (state.closed.isNotEmpty()) {
                item {
                    Text(
                        stringResource(Res.string.sankalpa_past),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                    )
                }
            }
            items(state.closed, key = { it.id }) { vow ->
                ClosedVowCard(vow, onRemove = { onIntent(SankalpaIntent.Remove(vow.id)) })
            }
        }
    }
}

@Composable
private fun NewButton(onNewVow: () -> Unit) {
    val label = stringResource(Res.string.sankalpa_new)
    IconButton(
        onClick = onNewVow,
        modifier = Modifier.testTag(SankalpaTags.NEW).semantics { contentDescription = label },
    ) { Icon(PranaIcons.Add, contentDescription = null) }
}

/** What a sankalpa is, and a large button for the first one. */
@Composable
private fun NoVows(onNewVow: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 64.dp),
    ) {
        Image(PageIcons.Sankalpa, contentDescription = null, Modifier.size(56.dp))
        Text(stringResource(Res.string.sankalpa_empty), textAlign = TextAlign.Center)
        PrimaryButton(onClick = onNewVow, modifier = Modifier.testTag(SankalpaTags.NEW_FIRST)) {
            Text(stringResource(Res.string.sankalpa_new))
        }
    }
}

/** Goes to the item at [index] when there is one, but never again after that. */
@Composable
private fun ScrollOnce(list: LazyListState, index: Int) {
    var isDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(index) {
        if (isDone || index < 0) return@LaunchedEffect
        list.scrollToItem(index)
        isDone = true
    }
}
