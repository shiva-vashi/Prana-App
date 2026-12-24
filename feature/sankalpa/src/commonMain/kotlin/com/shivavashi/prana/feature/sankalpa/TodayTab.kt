package com.shivavashi.prana.feature.sankalpa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.RoundCheck
import com.shivavashi.prana.designsystem.SmallHint
import com.shivavashi.prana.feature.sankalpa.generated.resources.Res
import com.shivavashi.prana.feature.sankalpa.generated.resources.today_done
import com.shivavashi.prana.feature.sankalpa.generated.resources.today_later
import com.shivavashi.prana.feature.sankalpa.generated.resources.today_none
import com.shivavashi.prana.feature.sankalpa.generated.resources.today_numbers
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_today_done
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_today_kept
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_yesterday
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_yesterday_hide
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_yesterday_kept
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_yesterday_show
import com.shivavashi.prana.feature.sankalpa.generated.resources.vow_yesterday_unfinished
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowTurn
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.stringResource

/** The action at [position] of [vow], to be done by [lastDay]. */
private data class DayAction(val vow: Vow, val position: Int, val isDone: Boolean, val lastDay: LocalDate)

/** Every action whose turn can still be ticked and is one of [turns], in the order of the vows. */
private fun List<ActiveVow>.actionsIn(turns: (VowTurn) -> Boolean): List<DayAction> =
    filter { it.vow.target == null }.flatMap { (vow, progress) ->
        progress.openTurns.filter(turns).flatMap { turn ->
            val done = vow.doneIn(turn)
            vow.actions.indices.map { DayAction(vow, it, isDone = it in done, lastDay = turn.last) }
        }
    }

/**
 * Today's actions of all vows in one list, those left first. Then what can wait for another day, the numbers, and
 * yesterday's actions behind a button.
 */
@Composable
internal fun TodayTab(active: List<ActiveVow>, onIntent: (SankalpaIntent) -> Unit) {
    val today = active.first().today
    val yesterday = today.minus(1, DateTimeUnit.DAY)
    val actions = active.actionsIn { it.last == today }
    val (done, left) = actions.partition { it.isDone }
    val later = active.actionsIn { it.last > today }.sortedWith(compareBy({ it.isDone }, { it.lastDay }))
    val numbers = active.filter { it.vow.target != null && it.progress.openTurns.isNotEmpty() }
    val missed = active.actionsIn { it.last == yesterday }
    TabList {
        item {
            when {
                actions.isEmpty() -> Text(stringResource(Res.string.today_none), Modifier.padding(vertical = 16.dp))
                left.isEmpty() -> Heading(stringResource(Res.string.vow_today_kept))
                else -> Heading(
                    stringResource(Res.string.vow_today_done, done.size.toString(), actions.size.toString()),
                )
            }
        }
        if (left.isNotEmpty()) item { DayActions(left, today, onIntent) }
        if (done.isNotEmpty()) {
            if (left.isNotEmpty()) item { Heading(stringResource(Res.string.today_done)) }
            item { DayActions(done, today, onIntent) }
        }
        if (later.isNotEmpty()) {
            item { Heading(stringResource(Res.string.today_later)) }
            item { DayActions(later, today, onIntent) }
        }
        if (numbers.isNotEmpty()) {
            item { Heading(stringResource(Res.string.today_numbers)) }
            item { Numbers(numbers, onIntent) }
        }
        if (missed.isNotEmpty()) item { Yesterday(missed, yesterday, onIntent) }
    }
}

/** For actions that were done but not ticked. */
@Composable
private fun Yesterday(actions: List<DayAction>, yesterday: LocalDate, onIntent: (SankalpaIntent) -> Unit) = Column {
    var isShown by rememberSaveable { mutableStateOf(false) }
    val isKept = actions.all { it.isDone }
    val label = when {
        isShown -> Res.string.vow_yesterday_hide
        isKept -> Res.string.vow_yesterday_show
        else -> Res.string.vow_yesterday_unfinished
    }
    TextButton(
        onClick = { isShown = !isShown },
        contentPadding = PaddingValues(),
        modifier = Modifier.testTag(SankalpaTags.YESTERDAY),
    ) { Text(stringResource(label)) }
    if (isShown) {
        Heading(
            stringResource(if (isKept) Res.string.vow_yesterday_kept else Res.string.vow_yesterday),
            Modifier.padding(bottom = 12.dp),
        )
        DayActions(actions, yesterday, onIntent)
    }
}

@Composable
private fun Heading(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)

@Composable
private fun DayActions(actions: List<DayAction>, day: LocalDate, onIntent: (SankalpaIntent) -> Unit) =
    Card(Modifier.fillMaxWidth()) {
        actions.forEachIndexed { index, (vow, position, isDone, lastDay) ->
            if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(isDone, role = Role.Checkbox) {
                        onIntent(SankalpaIntent.SetDone(vow, day, position, it))
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag(SankalpaTags.tick(vow.id, day, position)),
            ) {
                RoundCheck(isDone)
                Column(Modifier.weight(1f)) {
                    Text(vow.actions[position], style = MaterialTheme.typography.bodyLarge)
                    SmallHint(vow.name)
                }
                if (lastDay > day && !isDone) SmallHint(daysLeftText(day, lastDay))
            }
        }
    }
