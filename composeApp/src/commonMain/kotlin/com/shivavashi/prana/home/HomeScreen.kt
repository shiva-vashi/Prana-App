@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.LargePageTopBar
import com.shivavashi.prana.designsystem.PageIcon
import com.shivavashi.prana.generated.resources.Res
import com.shivavashi.prana.generated.resources.home_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * One section of the app on the Home page. To add a section, add a tile for it
 * in `AppNavHost` (and its route); the grid lays it out.
 */
data class HomeTile(
    /** Stable id, also the tile's test tag suffix. */
    val key: String,
    val icon: ImageVector,
    val title: StringResource,
    val subtitle: StringResource,
    /** How it stands today, shown instead of [subtitle]; null when there is nothing to say. */
    val status: String? = null,
    val onClick: () -> Unit,
)

object HomeTags {
    const val GRID = "home_grid"
    const val TILE_PREFIX = "home_tile_"
}

/** The master page: the [shortcuts] above a grid of the app's sections. */
@Composable
fun HomeScreen(tiles: List<HomeTile>, shortcuts: @Composable () -> Unit = {}) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = { LargePageTopBar(stringResource(Res.string.home_title), scroll) },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(padding).testTag(HomeTags.GRID),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) { shortcuts() }
            items(tiles) { tile -> Tile(tile) }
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
            PageIcon(tile.icon, Modifier.size(40.dp))
            Text(stringResource(tile.title), style = MaterialTheme.typography.titleMedium)
            Text(
                tile.status ?: stringResource(tile.subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
