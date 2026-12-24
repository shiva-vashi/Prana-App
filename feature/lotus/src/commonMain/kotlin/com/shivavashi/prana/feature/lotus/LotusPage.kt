@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.lotus

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.shivavashi.prana.designsystem.MessageEffect
import com.shivavashi.prana.designsystem.PageTopBar
import com.shivavashi.prana.feature.lotus.generated.resources.Res
import com.shivavashi.prana.feature.lotus.generated.resources.error_storage

/** The frame of both pages: the bar with [title], and a message when something can't be saved. */
@Composable
internal fun LotusPage(
    title: String,
    hasError: Boolean,
    onIntent: (LotusIntent) -> Unit,
    onBack: () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val snackbars = remember { SnackbarHostState() }
    MessageEffect(Res.string.error_storage.takeIf { hasError }, snackbars) { onIntent(LotusIntent.DismissError) }
    Scaffold(
        topBar = { PageTopBar(title, onBack) },
        snackbarHost = { SnackbarHost(snackbars) },
        content = content,
    )
}
