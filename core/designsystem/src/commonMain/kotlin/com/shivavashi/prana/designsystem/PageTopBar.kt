@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.designsystem

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The top bar of a page: [title] in the middle on up to [maxLines] lines, which must fit in [height]. */
@Composable
fun PageTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    height: Dp = TopAppBarDefaults.TopAppBarExpandedHeight,
    titleTag: String = "",
    backTag: String = "",
    actions: @Composable RowScope.() -> Unit = {},
) {
    CenterAlignedTopAppBar(
        title = {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag(titleTag),
            )
        },
        modifier = modifier,
        navigationIcon = { BackButton(onBack, Modifier.testTag(backTag)) },
        actions = actions,
        expandedHeight = height,
    )
}

/**
 * The top bar of a main page, with a large [title] that becomes small while the page scrolls. The page needs
 * `Modifier.nestedScroll(scroll.nestedScrollConnection)`.
 */
@Composable
fun LargePageTopBar(
    title: String,
    scroll: TopAppBarScrollBehavior,
    onBack: (() -> Unit)? = null,
    backTag: String = "",
    actions: @Composable RowScope.() -> Unit = {},
) {
    LargeTopAppBar(
        title = { Text(title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = { if (onBack != null) BackButton(onBack, Modifier.testTag(backTag)) },
        actions = actions,
        expandedHeight = 112.dp,
        colors = TopAppBarDefaults.topAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.background),
        scrollBehavior = scroll,
    )
}
