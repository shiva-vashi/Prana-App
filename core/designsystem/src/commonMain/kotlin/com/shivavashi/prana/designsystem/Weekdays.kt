package com.shivavashi.prana.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.generated.resources.Res
import com.shivavashi.prana.designsystem.generated.resources.day_1
import com.shivavashi.prana.designsystem.generated.resources.day_2
import com.shivavashi.prana.designsystem.generated.resources.day_3
import com.shivavashi.prana.designsystem.generated.resources.day_4
import com.shivavashi.prana.designsystem.generated.resources.day_5
import com.shivavashi.prana.designsystem.generated.resources.day_6
import com.shivavashi.prana.designsystem.generated.resources.day_7
import com.shivavashi.prana.designsystem.generated.resources.day_medium_1
import com.shivavashi.prana.designsystem.generated.resources.day_medium_2
import com.shivavashi.prana.designsystem.generated.resources.day_medium_3
import com.shivavashi.prana.designsystem.generated.resources.day_medium_4
import com.shivavashi.prana.designsystem.generated.resources.day_medium_5
import com.shivavashi.prana.designsystem.generated.resources.day_medium_6
import com.shivavashi.prana.designsystem.generated.resources.day_medium_7
import com.shivavashi.prana.designsystem.generated.resources.day_short_1
import com.shivavashi.prana.designsystem.generated.resources.day_short_2
import com.shivavashi.prana.designsystem.generated.resources.day_short_3
import com.shivavashi.prana.designsystem.generated.resources.day_short_4
import com.shivavashi.prana.designsystem.generated.resources.day_short_5
import com.shivavashi.prana.designsystem.generated.resources.day_short_6
import com.shivavashi.prana.designsystem.generated.resources.day_short_7
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.stringResource

/**
 * A round button with a letter for each day, Monday first. The last [chosen] one can't be turned off. [tag] is the test
 * tag of a day.
 */
@Composable
fun WeekdayButtons(
    chosen: Set<DayOfWeek>,
    onToggle: (DayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
    tag: (DayOfWeek) -> String = { "" },
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier.fillMaxWidth()) {
        DayOfWeek.entries.forEach { day ->
            val name = stringResource(dayNames[day.ordinal])
            val isChosen = day in chosen
            val colors = MaterialTheme.colorScheme
            Surface(
                checked = isChosen,
                onCheckedChange = { onToggle(day) },
                enabled = !isChosen || chosen.size > 1,
                shape = CircleShape,
                color = if (isChosen) colors.primary else colors.surfaceVariant,
                contentColor = if (isChosen) colors.onPrimary else colors.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .wrapContentWidth()
                    .widthIn(max = 44.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .testTag(tag(day)),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.semantics { contentDescription = name }) {
                    Text(
                        stringResource(shortDayNames[day.ordinal]),
                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
            }
        }
    }
}

/** "Mon, Thu", in the app's language. */
@Composable
fun formatWeekdays(days: Set<DayOfWeek>): String =
    days.sorted().map { stringResource(mediumDayNames[it.ordinal]) }.joinToString()

private val dayNames = listOf(
    Res.string.day_1,
    Res.string.day_2,
    Res.string.day_3,
    Res.string.day_4,
    Res.string.day_5,
    Res.string.day_6,
    Res.string.day_7,
)

private val shortDayNames = listOf(
    Res.string.day_short_1,
    Res.string.day_short_2,
    Res.string.day_short_3,
    Res.string.day_short_4,
    Res.string.day_short_5,
    Res.string.day_short_6,
    Res.string.day_short_7,
)

private val mediumDayNames = listOf(
    Res.string.day_medium_1,
    Res.string.day_medium_2,
    Res.string.day_medium_3,
    Res.string.day_medium_4,
    Res.string.day_medium_5,
    Res.string.day_medium_6,
    Res.string.day_medium_7,
)
