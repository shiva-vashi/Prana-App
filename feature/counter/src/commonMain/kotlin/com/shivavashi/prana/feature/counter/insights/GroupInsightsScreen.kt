@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.counter.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.feature.counter.ui.TestTags
import com.shivavashi.prana.feature.counter.ui.formatCount
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.GroupProgress
import com.shivavashi.prana.model.JapaCount

/** A group's insights: totals per count and japa per day. */
@Composable
fun GroupInsightsScreen(state: GroupInsightsState, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(state.progress?.group?.name ?: "Insights", maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = "Back" }) {
                        Text("←", style = MaterialTheme.typography.titleLarge)
                    }
                },
            )
        },
    ) { padding ->
        val progress = state.progress ?: return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().padding(padding).testTag(TestTags.INSIGHTS),
        ) {
            item { Summary(progress) }
            item { PerCountChart(progress) }
            item { PerDayChart(state) }
        }
    }
}

@Composable
private fun Summary(progress: GroupProgress) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "${formatCount(progress.done)} / ${formatCount(progress.group.target)}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            val parts = buildList {
                add("${(progress.progress * PERCENT).toInt()}% done")
                if (!progress.isCompleted) add("${formatCount(progress.remaining)} to go")
                progress.dailyPace?.let { add("${formatCount(it)} a day to finish on time") }
            }
            Text(
                parts.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PerCountChart(progress: GroupProgress) {
    ChartCard("Japa by count") {
        if (progress.counts.isEmpty()) {
            Hint("No counts in this group yet.")
            return@ChartCard
        }
        val counts = progress.counts.sortedByDescending { it.done }
        val max = counts.maxOf { it.done }.coerceAtLeast(1)
        counts.forEach { count -> CountBar(count, max) }
    }
}

@Composable
private fun CountBar(count: JapaCount, max: Int) {
    Column(Modifier.padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                count.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                count.goal?.let { "${formatCount(count.done)} / ${formatCount(it)}" } ?: formatCount(count.done),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.fillMaxWidth().height(BAR_THICKNESS.dp).clip(BAR_SHAPE)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            val fraction = count.done.toFloat() / max
            if (fraction > 0f) {
                Box(
                    Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(BAR_SHAPE)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@Composable
private fun PerDayChart(state: GroupInsightsState) {
    ChartCard("Japa per day · last ${GroupInsightsViewModel.DAYS_SHOWN} days") {
        val days = state.days
        val max = days.maxOfOrNull { it.amount } ?: 0
        if (max == 0) {
            Hint("No japa recorded in these days yet. Each day's japa is saved from now on and shows up here.")
            return@ChartCard
        }
        Text(
            "Best day ${formatCount(max)} · total ${formatCount(days.sumOf { it.amount })}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth().height(DAY_CHART_HEIGHT.dp),
        ) {
            days.forEach { day -> DayBar(day, max, Modifier.weight(1f)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            days.forEach { day ->
                Text(
                    day.day.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        state.firstRecorded?.let { Hint("Recorded since $it.") }
    }
}

@Composable
private fun DayBar(day: DayTotal, max: Int, modifier: Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxHeight()) {
        Spacer(Modifier.weight(1f))
        val fraction = day.amount.toFloat() / max
        if (fraction > 0f) {
            Box(
                Modifier.fillMaxWidth().fillMaxHeight(fraction)
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .semantics { contentDescription = "${day.day}: ${day.amount}" },
            )
        } else {
            Box(Modifier.fillMaxWidth().height(2.dp).background(MaterialTheme.colorScheme.surfaceVariant))
        }
    }
}

@Composable
private fun ChartCard(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
}

private const val PERCENT = 100
private const val BAR_THICKNESS = 12
private const val DAY_CHART_HEIGHT = 140
private val BAR_SHAPE = RoundedCornerShape(6.dp)
