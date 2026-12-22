@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.counter.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.common.formatCount
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.action_back
import com.shivavashi.prana.feature.counter.generated.resources.count_row_amount_goal
import com.shivavashi.prana.feature.counter.generated.resources.days_count
import com.shivavashi.prana.feature.counter.generated.resources.group_action_insights
import com.shivavashi.prana.feature.counter.generated.resources.insights_avg
import com.shivavashi.prana.feature.counter.generated.resources.insights_best
import com.shivavashi.prana.feature.counter.generated.resources.insights_daily
import com.shivavashi.prana.feature.counter.generated.resources.insights_days_left
import com.shivavashi.prana.feature.counter.generated.resources.insights_empty_days
import com.shivavashi.prana.feature.counter.generated.resources.insights_no_counts
import com.shivavashi.prana.feature.counter.generated.resources.insights_pace
import com.shivavashi.prana.feature.counter.generated.resources.insights_percent_done
import com.shivavashi.prana.feature.counter.generated.resources.insights_share
import com.shivavashi.prana.feature.counter.generated.resources.insights_share_value
import com.shivavashi.prana.feature.counter.generated.resources.insights_to_go
import com.shivavashi.prana.feature.counter.generated.resources.insights_today
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.GroupProgress
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** A group's insights: daily progress against the pace needed, and each count's share. */
@Composable
fun GroupInsightsScreen(state: GroupInsightsState, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            val backLabel = stringResource(Res.string.action_back)
            TopAppBar(
                title = {
                    Text(
                        state.progress?.group?.name ?: stringResource(Res.string.group_action_insights),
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
        val progress = state.progress ?: return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().padding(padding).testTag(TestTags.INSIGHTS),
        ) {
            item { Summary(progress) }
            item { DailyChart(state.days, state.today, progress.dailyPace) }
            item { ShareByCount(progress) }
        }
    }
}

@Composable
private fun Summary(progress: GroupProgress) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                stringResource(
                    Res.string.count_row_amount_goal,
                    formatCount(progress.done),
                    formatCount(progress.group.target),
                ),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            val parts = buildList {
                add(stringResource(Res.string.insights_percent_done, "${(progress.progress * PERCENT).toInt()}%"))
                if (!progress.isCompleted) {
                    add(
                        stringResource(Res.string.insights_to_go, formatCount(progress.remaining)),
                    )
                }
                progress.daysLeft?.takeIf { it >= 0 && !progress.isCompleted }?.let {
                    add(
                        stringResource(
                            Res.string.insights_days_left,
                            pluralStringResource(Res.plurals.days_count, it, formatCount(it)),
                        ),
                    )
                }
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
internal fun DailyChart(days: List<DayTotal>, today: LocalDate?, pace: Int?, showStats: Boolean = true) {
    ChartCard(stringResource(Res.string.insights_daily)) {
        val past = days.filter { today == null || it.day <= today }
        val active = past.filter { it.amount > 0 }
        val stats = buildList {
            if (today != null) {
                val amount = days.firstOrNull { it.day == today }?.amount ?: 0
                add(stringResource(Res.string.insights_today, formatCount(amount)))
            }
            if (active.isNotEmpty()) {
                add(stringResource(Res.string.insights_best, formatCount(active.maxOf { it.amount })))
                add(stringResource(Res.string.insights_avg, formatCount(active.sumOf { it.amount } / active.size)))
            }
        }
        // A count's page lists its own stats, over its whole history rather than the days drawn.
        if (showStats) Text(stats.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
        if (pace != null) {
            Text(
                stringResource(Res.string.insights_pace, formatCount(pace)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
        Spacer(Modifier.height(12.dp))
        val max = maxOf(days.maxOfOrNull { it.amount } ?: 0, pace ?: 0, 1)
        val todayIndex = days.indexOfFirst { it.day == today }.coerceAtLeast(0)
        val listState = rememberLazyListState(
            initialFirstVisibleItemIndex = (todayIndex - VISIBLE_BEFORE_TODAY).coerceAtLeast(0),
        )
        // Few days: stretch to fill the card. Many: fixed-width bars that scroll, starting near today.
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val fit = (maxWidth - COLUMN_GAP.dp * (days.size - 1)) / days.size.coerceAtLeast(1)
            val columnWidth = maxOf(fit, COLUMN_WIDTH.dp).coerceAtMost(MAX_COLUMN_WIDTH.dp)
            LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(COLUMN_GAP.dp)) {
                itemsIndexed(days) { index, day ->
                    DayColumn(
                        width = columnWidth,
                        day = day,
                        max = max,
                        pace = pace,
                        isToday = day.day == today,
                        isFuture = today != null && day.day > today,
                        showMonth = index == 0 || day.day.day == 1,
                    )
                }
            }
        }
        if (showStats && active.isEmpty()) {
            Hint(stringResource(Res.string.insights_empty_days))
        }
    }
}

@Composable
private fun DayColumn(
    width: Dp,
    day: DayTotal,
    max: Int,
    pace: Int?,
    isToday: Boolean,
    isFuture: Boolean,
    showMonth: Boolean,
) {
    val barColor = when {
        pace != null && day.amount >= pace -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.primary.copy(alpha = BELOW_PACE_ALPHA)
    }
    val track = MaterialTheme.colorScheme.surfaceVariant
    val paceColor = MaterialTheme.colorScheme.tertiary
    val todayTint = if (isToday) MaterialTheme.colorScheme.primary.copy(alpha = TODAY_TINT_ALPHA) else Color.Transparent
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(width).clip(RoundedCornerShape(6.dp)).background(todayTint)
            .semantics { contentDescription = "${day.day}: ${day.amount}" },
    ) {
        Text(
            if (day.amount > 0) compact(day.amount) else "",
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
        Canvas(Modifier.width(width).height(BAR_AREA_HEIGHT.dp).padding(horizontal = width * BAR_INSET)) {
            val fraction = day.amount.toFloat() / max
            if (fraction > 0f) {
                val h = size.height * fraction
                drawRoundRect(barColor, Offset(0f, size.height - h), Size(size.width, h), CornerRadius(4.dp.toPx()))
            } else if (!isFuture) {
                drawRect(track, Offset(0f, size.height - 2.dp.toPx()), Size(size.width, 2.dp.toPx()))
            }
            if (pace != null) {
                val reach = (width * BAR_INSET + COLUMN_GAP.dp).toPx()
                val y = size.height * (1f - pace.toFloat() / max)
                drawLine(
                    paceColor,
                    // Reach past the bar inset and the gap, so the line runs unbroken across days.
                    Offset(-reach, y),
                    Offset(size.width + reach, y),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
                )
            }
        }
        Text(
            day.day.day.toString(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            if (showMonth) monthShort(day.day) else "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun ShareByCount(progress: GroupProgress) {
    ChartCard(stringResource(Res.string.insights_share)) {
        if (progress.counts.isEmpty()) {
            Hint(stringResource(Res.string.insights_no_counts))
            return@ChartCard
        }
        val total = progress.done.coerceAtLeast(1)
        progress.counts.sortedByDescending { it.done }.forEach { count -> ShareBar(count, total) }
    }
}

@Composable
private fun ShareBar(count: Count, total: Int) {
    val fraction = count.done.toFloat() / total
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
                stringResource(
                    Res.string.insights_share_value,
                    formatCount(count.done),
                    "${(fraction * PERCENT).toInt()}%",
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.fillMaxWidth().height(BAR_THICKNESS.dp).clip(BAR_SHAPE)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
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
internal fun ChartCard(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
internal fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
    )
}

/** 1234 → "1.2k", so labels fit above a narrow bar. */
private fun compact(value: Int): String = when {
    value >= MILLION -> "${value / MILLION}.${value % MILLION / (MILLION / 10)}m"
    value >= THOUSAND -> "${value / THOUSAND}.${value % THOUSAND / (THOUSAND / 10)}k"
    else -> value.toString()
}

private fun monthShort(day: LocalDate): String = day.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }

private const val PERCENT = 100
private const val THOUSAND = 1_000
private const val MILLION = 1_000_000
private const val BAR_THICKNESS = 12
private const val COLUMN_WIDTH = 30
private const val MAX_COLUMN_WIDTH = 120
private const val COLUMN_GAP = 2
private const val BAR_INSET = 0.18f
private const val BAR_AREA_HEIGHT = 150
private const val VISIBLE_BEFORE_TODAY = 6
private const val BELOW_PACE_ALPHA = 0.55f
private const val TODAY_TINT_ALPHA = 0.12f
private val BAR_SHAPE = RoundedCornerShape(6.dp)
