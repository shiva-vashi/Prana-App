@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll

/**
 * A simple page: a top bar with [title] and a back button, [content] below it, and messages in [snackbar].
 * [isMain] makes the title large. [actions] are the buttons at the end of the bar.
 */
@Composable
fun PageScaffold(
    title: String,
    onBack: () -> Unit,
    snackbar: SnackbarHostState? = null,
    isMain: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = if (isMain) Modifier.nestedScroll(scroll.nestedScrollConnection) else Modifier,
        topBar = {
            if (isMain) {
                LargePageTopBar(title, scroll, onBack, actions = actions)
            } else {
                PageTopBar(title, onBack, actions = actions)
            }
        },
        snackbarHost = { snackbar?.let { SnackbarHost(it) } },
    ) { padding -> Column(Modifier.padding(padding)) { content() } }
}
