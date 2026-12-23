@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.generated.resources.Res
import com.shivavashi.prana.generated.resources.home_continue
import com.shivavashi.prana.generated.resources.home_title
import com.shivavashi.prana.model.Count
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * One section of the app on the Home page. To add a section, add a tile for it
 * in `AppNavHost` (and its route); the grid lays it out.
 */
data class HomeTile(
    /** Stable id, also the tile's test tag suffix. */
    val key: String,
    val icon: String,
    val title: StringResource,
    val subtitle: StringResource,
    /** How it stands today, shown instead of [subtitle]; null when there is nothing to say. */
    val status: String? = null,
    val onClick: () -> Unit,
)

object HomeTags {
    const val GRID = "home_grid"
    const val CONTINUE = "home_continue"
    const val TILE_PREFIX = "home_tile_"
}

/** The master page: the count to go on with, if there is one, above a grid of the app's sections. */
@Composable
fun HomeScreen(tiles: List<HomeTile>, lastCount: Count? = null, onContinue: (Long) -> Unit = {}) {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(Res.string.home_title)) }) }) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(padding).testTag(HomeTags.GRID),
        ) {
            // No keys: with them the grid would stay at the first tile when this card appears above it, out of view.
            if (lastCount != null) {
                item(span = { GridItemSpan(maxLineSpan) }) { ContinueCard(lastCount) { onContinue(lastCount.id) } }
            }
            items(tiles) { tile -> Tile(tile) }
        }
    }
}

/** A low row in the tiles' own colour, so that it leads the page without outweighing them. */
@Composable
private fun ContinueCard(count: Count, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth().testTag(HomeTags.CONTINUE)) {
        val goal = count.goal
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(Res.string.home_continue),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        count.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    listOfNotNull(count.done, goal).joinToString(" / ") { formatCount(it) },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            if (goal != null) {
                LinearProgressIndicator(progress = { count.progress }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Tile(tile: HomeTile) {
    Card(
        onClick = tile.onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp).testTag(HomeTags.TILE_PREFIX + tile.key),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(16.dp)) {
            Text(tile.icon, style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(tile.title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                tile.status ?: stringResource(tile.subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
