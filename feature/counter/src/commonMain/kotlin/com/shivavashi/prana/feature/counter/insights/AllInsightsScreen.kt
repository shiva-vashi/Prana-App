package com.shivavashi.prana.feature.counter.insights

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.PageScaffold
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.SmallHint
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.all_insights_since
import com.shivavashi.prana.feature.counter.generated.resources.all_insights_title
import com.shivavashi.prana.feature.counter.generated.resources.all_insights_without_days
import com.shivavashi.prana.feature.counter.generated.resources.deleted_open
import com.shivavashi.prana.feature.counter.generated.resources.deleted_open_sub
import com.shivavashi.prana.feature.counter.generated.resources.insights_no_history
import com.shivavashi.prana.feature.counter.generated.resources.insights_total
import org.jetbrains.compose.resources.stringResource

/** The japa of all counts together, with the way to the deleted ones while there are any. */
@Composable
fun AllInsightsScreen(state: AllInsightsState, onOpenDeleted: () -> Unit, onBack: () -> Unit) {
    PageScaffold(title = stringResource(Res.string.all_insights_title), onBack = onBack) {
        if (state.isLoading) return@PageScaffold
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().testTag(TestTags.INSIGHTS),
        ) {
            item { AllJapaTotal(state) }
            if (state.stats.since == null) {
                item { InsightsHint(stringResource(Res.string.insights_no_history)) }
            } else {
                item { Stats(state.stats, since = Res.string.all_insights_since) }
                item { DailyChart(state.days, state.today, pace = null, showStats = false) }
            }
            if (state.deletedCounts > 0) item { DeletedCountsCard(state.deletedCounts, onOpenDeleted) }
        }
    }
}

@Composable
fun AllJapaTotal(state: AllInsightsState) {
    ChartCard(stringResource(Res.string.insights_total)) {
        Text(
            formatCount(state.total),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        if (state.withoutDays != 0L) {
            InsightsHint(stringResource(Res.string.all_insights_without_days, formatCount(state.withoutDays)))
        }
    }
}

@Composable
fun DeletedCountsCard(number: Int, onOpen: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable(
                onClick = onOpen,
            ).testTag(TestTags.OPEN_DELETED).padding(16.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.deleted_open, formatCount(number)),
                    style = MaterialTheme.typography.bodyLarge,
                )
                SmallHint(stringResource(Res.string.deleted_open_sub))
            }
            Icon(
                PranaIcons.ChevronRight,
                contentDescription = null,
                Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.outline,
            )
        }
    }
}
