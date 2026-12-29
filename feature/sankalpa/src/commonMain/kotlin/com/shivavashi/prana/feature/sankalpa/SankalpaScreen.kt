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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.ChoiceBar
import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.PageScaffold
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.PrimaryButton
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.history_empty
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_empty
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_new
import com.shivavashi.prana.feature.sankalpa.generated.resources.sankalpa_title
import com.shivavashi.prana.feature.sankalpa.generated.resources.tab_history
import com.shivavashi.prana.feature.sankalpa.generated.resources.tab_sankalpas
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_today
import com.shivavashi.prana.model.Vow
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** Stable tags for UI tests. */
object SankalpaTags {
    const val LIST = "sankalpa_list"
    const val NEW = "sankalpa_new"
    const val NEW_FIRST = "sankalpa_new_first"
    const val YESTERDAY = "sankalpa_yesterday"

    /** Followed by the name of a [SankalpaTab]. */
    const val TAB_PREFIX = "sankalpa_tab_"

    // Followed by the vow's id.
    const val VOW_PREFIX = "sankalpa_vow_"
    const val HEADER_PREFIX = "sankalpa_header_"
    const val EDIT_PREFIX = "sankalpa_edit_"
    const val END_PREFIX = "sankalpa_end_"
    const val SHARE_PREFIX = "sankalpa_share_"
    const val REMOVE_PREFIX = "sankalpa_remove_"

    const val ADD_AMOUNT_PREFIX = "sankalpa_add_amount_"
    const val AMOUNT = "sankalpa_amount"
    const val SAVE_AMOUNT = "sankalpa_save_amount"

    /** Opens what was added on [day], to correct it. */
    fun amountOf(vowId: Long, day: LocalDate) = "sankalpa_amount_${vowId}_$day"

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

    // Each opens a part of the form, which closes with the last one.
    const val ACTIONS = "sankalpa_actions"
    const val RHYTHM = "sankalpa_rhythm"
    const val PART_DONE = "sankalpa_part_done"

    /** Followed by the name of a [RhythmChoice]. */
    const val RHYTHM_PREFIX = "sankalpa_rhythm_"

    /** Followed by the name of a day. */
    const val WEEKDAY_PREFIX = "sankalpa_weekday_"

    // Followed by whether that is chosen: a set date, or a number.
    const val MONTH_PREFIX = "sankalpa_month_"
    const val TARGET_PREFIX = "sankalpa_target_"
    const val MONTH_DAY = "sankalpa_month_day"
    const val TARGET_AMOUNT = "sankalpa_target_amount"
    const val UNIT = "sankalpa_unit"
    const val COUNTS_JAPA = "sankalpa_counts_japa"
    const val FIRST_DAY = "sankalpa_first_day"
    const val LAST_DAY = "sankalpa_last_day"
}

/** The parts of the page. */
enum class SankalpaTab { TODAY, SANKALPAS, HISTORY }

/** What to do today, the active vows, and the completed and ended ones, each in a tab. */
@Composable
fun SankalpaScreen(
    state: SankalpaState,
    onIntent: (SankalpaIntent) -> Unit,
    onNewVow: () -> Unit,
    onBack: () -> Unit,
    /** The vow to show opened at first. */
    shownVowId: Long? = null,
    onEditVow: (Long) -> Unit = {},
) {
    val isForOne = shownVowId != null && shownVowId > 0
    var tab by rememberSaveable { mutableStateOf(if (isForOne) SankalpaTab.SANKALPAS else SankalpaTab.TODAY) }
    val snackbar = remember { SnackbarHostState() }
    SankalpaMessages(state, snackbar, onIntent)
    // A new vow begins with today's actions.
    val onNew = {
        tab = SankalpaTab.TODAY
        onNewVow()
    }
    PageScaffold(
        title = stringResource(Res.string.sankalpa_title),
        onBack = onBack,
        snackbar = snackbar,
        actions = { NewButton(onNew) },
    ) {
        if (state.active.isEmpty() && state.closed.isEmpty()) {
            TabList { if (!state.isLoading) item { NoVows(onNew) } }
        } else {
            ChoiceBar(
                options = SankalpaTab.entries,
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                tag = { SankalpaTags.TAB_PREFIX + it.name },
            ) { stringResource(it.title()) }
            // Each tab keeps its place and its open cards.
            rememberSaveableStateHolder().SaveableStateProvider(tab) {
                when (tab) {
                    SankalpaTab.TODAY -> if (state.active.isEmpty()) {
                        TabList { item { NoVows(onNew) } }
                    } else {
                        TodayTab(state.active, onIntent)
                    }
                    SankalpaTab.SANKALPAS -> ActiveVows(state.active, onIntent, onNew, shownVowId, onEditVow)
                    SankalpaTab.HISTORY -> History(state.closed, onIntent)
                }
            }
        }
    }
}

fun SankalpaTab.title() = when (this) {
    SankalpaTab.TODAY -> Res.string.vow_today
    SankalpaTab.SANKALPAS -> Res.string.tab_sankalpas
    SankalpaTab.HISTORY -> Res.string.tab_history
}

@Composable
internal fun TabList(list: LazyListState = rememberLazyListState(), content: LazyListScope.() -> Unit) = LazyColumn(
    state = list,
    verticalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    modifier = Modifier.fillMaxSize().testTag(SankalpaTags.LIST),
    content = content,
)

@Composable
fun ActiveVows(
    active: List<ActiveVow>,
    onIntent: (SankalpaIntent) -> Unit,
    onNewVow: () -> Unit,
    shownVowId: Long?,
    onEditVow: (Long) -> Unit,
) {
    val list = rememberLazyListState()
    ScrollOnce(list, active.indexOfFirst { it.vow.id == shownVowId })
    TabList(list) {
        if (active.isEmpty()) item { NoVows(onNewVow) }
        items(active, key = { it.vow.id }) {
            ActiveVowCard(
                it,
                isOpenAtFirst = it.vow.id == shownVowId,
                onIntent = onIntent,
                onEdit = { onEditVow(it.vow.id) },
            )
        }
    }
}

@Composable
fun History(closed: List<Vow>, onIntent: (SankalpaIntent) -> Unit) = TabList {
    if (closed.isEmpty()) {
        item { Text(stringResource(Res.string.history_empty), Modifier.padding(vertical = 16.dp)) }
    }
    items(closed, key = { it.id }) { vow ->
        ClosedVowCard(vow, onRemove = { onIntent(SankalpaIntent.Remove(vow.id)) })
    }
}

@Composable
fun NewButton(onNewVow: () -> Unit) {
    val label = stringResource(Res.string.sankalpa_new)
    IconButton(
        onClick = onNewVow,
        modifier = Modifier.testTag(SankalpaTags.NEW).semantics { contentDescription = label },
    ) { Icon(PranaIcons.Add, contentDescription = null) }
}

/** What a sankalpa is, and a large button for the first one. */
@Composable
fun NoVows(onNewVow: () -> Unit) {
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
fun ScrollOnce(list: LazyListState, index: Int) {
    var isDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(index) {
        if (isDone || index < 0) return@LaunchedEffect
        list.scrollToItem(index)
        isDone = true
    }
}
