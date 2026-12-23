package com.shivavashi.prana.feature.crash

import androidx.compose.runtime.Composable

/** An email to write, to which the last crash's report is attached. */
internal data class ReportEmail(val to: String, val subject: String, val body: String)

/**
 * Opens the email app with a draft of [email]. Without an email app, and always on iPhone, opens the share menu
 * instead.
 */
@Composable
internal expect fun rememberSendReport(email: ReportEmail): () -> Unit
