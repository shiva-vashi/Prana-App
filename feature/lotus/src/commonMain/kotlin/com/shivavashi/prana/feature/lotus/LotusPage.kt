@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.lotus

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.shivavashi.prana.designsystem.BackButton
import com.shivavashi.prana.feature.lotus.generated.resources.Res
import com.shivavashi.prana.feature.lotus.generated.resources.error_storage
import org.jetbrains.compose.resources.stringResource

/** The frame of both pages: the bar with [title] and [actions], and a message when something can't be saved. */
@Composable
internal fun LotusPage(
    title: String,
    hasError: Boolean,
    onIntent: (LotusIntent) -> Unit,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val snackbars = remember { SnackbarHostState() }
    val errorText = stringResource(Res.string.error_storage)
    LaunchedEffect(hasError) {
        if (hasError) {
            snackbars.showSnackbar(errorText)
            onIntent(LotusIntent.DismissError)
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = { BackButton(onBack) },
                actions = actions,
            )
        },
        snackbarHost = { SnackbarHost(snackbars) },
        content = content,
    )
}
