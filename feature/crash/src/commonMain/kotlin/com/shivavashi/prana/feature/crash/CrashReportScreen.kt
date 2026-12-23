package com.shivavashi.prana.feature.crash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shivavashi.prana.designsystem.PageScaffold
import com.shivavashi.prana.feature.crash.generated.resources.Res
import com.shivavashi.prana.feature.crash.generated.resources.app_name
import com.shivavashi.prana.feature.crash.generated.resources.crash_ask_body
import com.shivavashi.prana.feature.crash.generated.resources.crash_ask_title
import com.shivavashi.prana.feature.crash.generated.resources.crash_delete
import com.shivavashi.prana.feature.crash.generated.resources.crash_email_body
import com.shivavashi.prana.feature.crash.generated.resources.crash_email_subject
import com.shivavashi.prana.feature.crash.generated.resources.crash_intro
import com.shivavashi.prana.feature.crash.generated.resources.crash_not_now
import com.shivavashi.prana.feature.crash.generated.resources.crash_send
import com.shivavashi.prana.feature.crash.generated.resources.crash_title
import com.shivavashi.prana.feature.crash.generated.resources.crash_view
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** After a crash, asks once whether to send the report to [supportEmail]. Shows nothing otherwise. */
@Composable
fun CrashReportQuestion(supportEmail: String, onView: () -> Unit, viewModel: CrashReportViewModel = koinViewModel()) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    if (report?.isAsked != false) return
    val send = rememberSend(supportEmail)
    val asked = { viewModel.onIntent(CrashReportIntent.ASKED) }
    AlertDialog(
        onDismissRequest = asked,
        title = { Text(stringResource(Res.string.crash_ask_title, stringResource(Res.string.app_name))) },
        text = { Text(stringResource(Res.string.crash_ask_body)) },
        confirmButton = {
            TextButton(
                onClick = {
                    asked()
                    send()
                },
                modifier = Modifier.testTag(CrashTags.ASK_SEND),
            ) { Text(stringResource(Res.string.crash_send)) }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    asked()
                    onView()
                },
                modifier = Modifier.testTag(CrashTags.ASK_VIEW),
            ) { Text(stringResource(Res.string.crash_view)) }
            TextButton(onClick = asked, modifier = Modifier.testTag(CrashTags.ASK_NOT_NOW)) {
                Text(stringResource(Res.string.crash_not_now))
            }
        },
    )
}

/** The whole report, to read, send or delete. */
@Composable
fun CrashReportScreen(supportEmail: String, onBack: () -> Unit, viewModel: CrashReportViewModel = koinViewModel()) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    val send = rememberSend(supportEmail)
    PageScaffold(title = stringResource(Res.string.crash_title), onBack = onBack) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        ) {
            Text(stringResource(Res.string.crash_intro), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = send, modifier = Modifier.testTag(CrashTags.SEND)) {
                    Text(stringResource(Res.string.crash_send))
                }
                TextButton(
                    onClick = {
                        viewModel.onIntent(CrashReportIntent.DELETE)
                        onBack()
                    },
                    modifier = Modifier.testTag(CrashTags.DELETE),
                ) { Text(stringResource(Res.string.crash_delete), color = MaterialTheme.colorScheme.error) }
            }
            Text(
                report?.text.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.testTag(CrashTags.TEXT),
            )
        }
    }
}

@Composable
private fun rememberSend(supportEmail: String): () -> Unit = rememberSendReport(
    ReportEmail(
        to = supportEmail,
        subject = stringResource(Res.string.crash_email_subject, stringResource(Res.string.app_name)),
        body = stringResource(Res.string.crash_email_body),
    ),
)

/** Whether there is a report to open. */
@Composable
fun hasCrashReport(): Boolean {
    val report by koinViewModel<CrashReportViewModel>().report.collectAsStateWithLifecycle()
    return report != null
}

object CrashTags {
    const val ASK_SEND = "crash_ask_send"
    const val ASK_VIEW = "crash_ask_view"
    const val ASK_NOT_NOW = "crash_ask_not_now"
    const val TEXT = "crash_text"
    const val SEND = "crash_send"
    const val DELETE = "crash_delete"
}
