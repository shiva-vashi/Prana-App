@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.counter.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.domain.usecase.CountStats
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.common.formatCount
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.action_back
import com.shivavashi.prana.feature.counter.generated.resources.count_row_amount_goal
import com.shivavashi.prana.feature.counter.generated.resources.count_row_completed
import com.shivavashi.prana.feature.counter.generated.resources.days_count
import com.shivavashi.prana.feature.counter.generated.resources.group_action_insights
import com.shivavashi.prana.feature.counter.generated.resources.insights_best_day
import com.shivavashi.prana.feature.counter.generated.resources.insights_best_day_value
import com.shivavashi.prana.feature.counter.generated.resources.insights_current_streak
import com.shivavashi.prana.feature.counter.generated.resources.insights_day_average
import com.shivavashi.prana.feature.counter.generated.resources.insights_goal_reached
import com.shivavashi.prana.feature.counter.generated.resources.insights_japa_today
import com.shivavashi.prana.feature.counter.generated.resources.insights_longest_streak
import com.shivavashi.prana.feature.counter.generated.resources.insights_no_history
import com.shivavashi.prana.feature.counter.generated.resources.insights_since
import com.shivavashi.prana.feature.counter.generated.resources.insights_to_go
import com.shivavashi.prana.feature.counter.generated.resources.insights_total
import com.shivavashi.prana.feature.counter.groups.formatDate
import com.shivavashi.prana.model.Count
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** A count's insights: total, streaks, best day and japa per day. */
@Composable
fun CountInsightsScreen(state: CountInsightsState, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            val backLabel = stringResource(Res.string.action_back)
            TopAppBar(
                title = {
                    Text(
                        state.count?.title ?: stringResource(Res.string.group_action_insights),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = backLabel }) {
                        Text("←", style = MaterialTheme.typography.titleLarge)
                    }
                },
            )
        },
    ) { padding ->
        val count = state.count ?: return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().padding(padding).testTag(TestTags.INSIGHTS),
        ) {
            item { Total(count) }
            if (state.stats.since == null) {
                item { Hint(stringResource(Res.string.insights_no_history)) }
            } else {
                item { Stats(state.stats) }
                item { DailyChart(state.days, state.today, pace = null, showStats = false) }
            }
        }
    }
}

@Composable
private fun Total(count: Count) {
    ChartCard(stringResource(Res.string.insights_total)) {
        val goal = count.goal
        Text(
            if (goal == null) {
                formatCount(count.done)
            } else {
                stringResource(Res.string.count_row_amount_goal, formatCount(count.done), formatCount(goal))
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        if (goal != null) {
            Text(
                when {
                    count.isCompleted -> stringResource(Res.string.count_row_completed)
                    count.isGoalReached -> stringResource(Res.string.insights_goal_reached)
                    else -> stringResource(Res.string.insights_to_go, formatCount(goal - count.done))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Stats(stats: CountStats) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat(stringResource(Res.string.insights_japa_today), formatCount(stats.today))
            Stat(stringResource(Res.string.insights_current_streak), days(stats.currentStreak))
            Stat(stringResource(Res.string.insights_longest_streak), days(stats.longestStreak))
            stats.bestDay?.let {
                Stat(
                    stringResource(Res.string.insights_best_day),
                    stringResource(Res.string.insights_best_day_value, formatCount(it.amount), formatDate(it.day)),
                )
            }
            Stat(stringResource(Res.string.insights_day_average), formatCount(stats.activeAverage))
            stats.since?.let { Hint(stringResource(Res.string.insights_since, formatDate(it))) }
        }
    }
}

@Composable
private fun days(value: Int): String = pluralStringResource(Res.plurals.days_count, value, formatCount(value))

@Composable
private fun Stat(label: String, value: String) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.End)
    }
}
