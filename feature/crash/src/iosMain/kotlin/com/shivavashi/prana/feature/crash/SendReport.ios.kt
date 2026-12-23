package com.shivavashi.prana.feature.crash

import androidx.compose.runtime.Composable
import com.shivavashi.prana.designsystem.presentShareSheet
import platform.Foundation.NSURL

// A mailto link can't carry a file, so the share sheet is used, which has no place for the address.
@Composable
internal actual fun rememberSendReport(email: ReportEmail): () -> Unit =
    { presentShareSheet(NSURL.fileURLWithPath(crashReportPath())) }
