package com.shivavashi.prana.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

/** Rows that belong together, in one rounded card with a thin line between them. A null row is left out. */
@Composable
fun RowGroup(vararg rows: (@Composable () -> Unit)?, modifier: Modifier = Modifier) = RowGroup(rows.asList(), modifier)

/** The same for a list of [rows]. */
@Composable
fun RowGroup(rows: List<(@Composable () -> Unit)?>, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column {
            rows.filterNotNull().forEachIndexed { index, row ->
                if (index > 0) HorizontalDivider(Modifier.padding(start = 16.dp))
                row()
            }
        }
    }
}

/** How far something is, 0..1, as a plain bar. */
@Composable
fun ProgressBar(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    LinearProgressIndicator(
        progress = progress,
        modifier = modifier.fillMaxWidth(),
        color = color,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}
