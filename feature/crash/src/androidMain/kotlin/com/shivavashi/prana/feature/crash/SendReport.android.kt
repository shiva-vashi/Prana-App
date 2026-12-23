package com.shivavashi.prana.feature.crash

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider

@Composable
internal actual fun rememberSendReport(email: ReportEmail): () -> Unit {
    val context = LocalContext.current
    return {
        val report = FileProvider.getUriForFile(context, "${context.packageName}.files", crashReportFile(context))
        val intent = inEmailApp(context, draft(email, report)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // The email app went away in between; the report stays, to be sent later.
        }
    }
}

/**
 * Opens [draft] in the email app, in a choice of them, or in the share menu without one. A `mailto:` selector would be
 * simpler, but Android 17 refuses it for a draft with a file.
 */
internal fun inEmailApp(context: Context, draft: Intent): Intent {
    val packages = context.packageManager
    val drafts = packages.queryIntentActivities(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")), 0)
        .map { it.activityInfo }
        .distinctBy { it.packageName }
        .mapNotNull { mail ->
            val takers = packages.queryIntentActivities(Intent(draft).setPackage(mail.packageName), 0)
                .map { it.activityInfo }
            // Gmail also has a page that sends files to its chat, so the one for mailto links goes first.
            val taker = takers.find { it.name == mail.name } ?: takers.firstOrNull()
            taker?.let { Intent(draft).setClassName(it.packageName, it.name) }
        }
    return when (drafts.size) {
        0 -> Intent.createChooser(draft, null)
        1 -> drafts.single()
        else -> Intent.createChooser(drafts.first(), null)
            .putExtra(Intent.EXTRA_INITIAL_INTENTS, drafts.drop(1).toTypedArray())
    }
}

internal fun draft(email: ReportEmail, report: Uri): Intent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_EMAIL, arrayOf(email.to))
    putExtra(Intent.EXTRA_SUBJECT, email.subject)
    putExtra(Intent.EXTRA_TEXT, email.body)
    putExtra(Intent.EXTRA_STREAM, report)
    // Lets the chosen app, and only it, read this one file.
    clipData = ClipData.newRawUri(null, report)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
}
