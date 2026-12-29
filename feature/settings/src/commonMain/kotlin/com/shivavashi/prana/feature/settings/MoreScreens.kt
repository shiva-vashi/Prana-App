package com.shivavashi.prana.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.PageIcon
import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.PageScaffold
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.RowGroup
import com.shivavashi.prana.designsystem.SmallHint
import com.shivavashi.prana.designsystem.TileIcons
import com.shivavashi.prana.feature.settings.generated.resources.Res
import com.shivavashi.prana.feature.settings.generated.resources.about_description
import com.shivavashi.prana.feature.settings.generated.resources.about_health
import com.shivavashi.prana.feature.settings.generated.resources.about_made_by
import com.shivavashi.prana.feature.settings.generated.resources.about_tagline
import com.shivavashi.prana.feature.settings.generated.resources.app_name
import com.shivavashi.prana.feature.settings.generated.resources.feedback_details
import com.shivavashi.prana.feature.settings.generated.resources.library_line
import com.shivavashi.prana.feature.settings.generated.resources.licences_apache
import com.shivavashi.prana.feature.settings.generated.resources.licences_intro
import com.shivavashi.prana.feature.settings.generated.resources.more_about
import com.shivavashi.prana.feature.settings.generated.resources.more_backup
import com.shivavashi.prana.feature.settings.generated.resources.more_backup_sub
import com.shivavashi.prana.feature.settings.generated.resources.more_cleanup
import com.shivavashi.prana.feature.settings.generated.resources.more_cleanup_sub
import com.shivavashi.prana.feature.settings.generated.resources.more_crash
import com.shivavashi.prana.feature.settings.generated.resources.more_crash_sub
import com.shivavashi.prana.feature.settings.generated.resources.more_feedback
import com.shivavashi.prana.feature.settings.generated.resources.more_feedback_sub
import com.shivavashi.prana.feature.settings.generated.resources.more_feedback_subject
import com.shivavashi.prana.feature.settings.generated.resources.more_licences
import com.shivavashi.prana.feature.settings.generated.resources.more_no_email
import com.shivavashi.prana.feature.settings.generated.resources.more_privacy
import com.shivavashi.prana.feature.settings.generated.resources.more_privacy_sub
import com.shivavashi.prana.feature.settings.generated.resources.more_reminder_sub
import com.shivavashi.prana.feature.settings.generated.resources.more_settings_sub
import com.shivavashi.prana.feature.settings.generated.resources.more_share
import com.shivavashi.prana.feature.settings.generated.resources.more_share_sub
import com.shivavashi.prana.feature.settings.generated.resources.more_share_text
import com.shivavashi.prana.feature.settings.generated.resources.more_shortcuts
import com.shivavashi.prana.feature.settings.generated.resources.more_shortcuts_sub
import com.shivavashi.prana.feature.settings.generated.resources.more_title
import com.shivavashi.prana.feature.settings.generated.resources.more_updates
import com.shivavashi.prana.feature.settings.generated.resources.more_updates_sub
import com.shivavashi.prana.feature.settings.generated.resources.more_version
import com.shivavashi.prana.feature.settings.generated.resources.privacy_read_online
import com.shivavashi.prana.feature.settings.generated.resources.privacy_updated
import com.shivavashi.prana.feature.settings.generated.resources.reminder_title
import com.shivavashi.prana.feature.settings.generated.resources.settings_title
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** Where each More row leads. */
enum class MoreDestination { CrashReport, Settings, Shortcuts, Reminder, Backup, Cleanup, Privacy, About, Licenses }

/**
 * The "More" page: feedback, updates, share, settings, shortcuts, reminders, backup, clean-up, privacy, about,
 * licences. The crash report's row is there only while there is one.
 */
@Composable
fun MoreScreen(onBack: () -> Unit, onOpen: (MoreDestination) -> Unit, hasCrashReport: Boolean = false) {
    val actions = rememberPlatformActions()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val appName = stringResource(Res.string.app_name)
    val feedbackSubject = stringResource(Res.string.more_feedback_subject, appName, actions.appVersion)
    val feedbackDetails =
        stringResource(Res.string.feedback_details, appName, actions.appVersion, actions.deviceInfo)
    val shareText =
        stringResource(
            Res.string.more_share_text,
            appName,
            stringResource(Res.string.about_tagline),
            actions.downloadUrl,
        )
    PageScaffold(title = stringResource(Res.string.more_title), onBack = onBack, snackbar = snackbar, isMain = true) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize().testTag(MoreTags.LIST),
        ) {
            item {
                RowGroup(
                    {
                        MoreRow(
                            PageIcons.Feedback,
                            stringResource(Res.string.more_feedback),
                            stringResource(Res.string.more_feedback_sub),
                            MoreTags.FEEDBACK,
                            leadsToPage = false,
                        ) {
                            val sent = actions.sendEmail(
                                to = AppInfo.SUPPORT_EMAIL,
                                subject = feedbackSubject,
                                body = feedbackBody(feedbackDetails),
                            )
                            if (!sent) {
                                scope.launch {
                                    snackbar.showSnackbar(getString(Res.string.more_no_email, AppInfo.SUPPORT_EMAIL))
                                }
                            }
                        }
                    },
                    crashReportRow(onOpen).takeIf { hasCrashReport },
                    {
                        MoreRow(
                            PageIcons.Updates,
                            stringResource(Res.string.more_updates),
                            stringResource(Res.string.more_updates_sub),
                            leadsToPage = false,
                        ) { actions.openStoreListing() }
                    },
                    {
                        MoreRow(
                            PageIcons.Share,
                            stringResource(Res.string.more_share, appName),
                            stringResource(Res.string.more_share_sub),
                            leadsToPage = false,
                        ) { actions.shareText(shareText) }
                    },
                )
            }
            item { OwnThings(onOpen) }
            item { AboutTheApp(actions.appVersion, onOpen) }
        }
    }
}

fun crashReportRow(onOpen: (MoreDestination) -> Unit): @Composable () -> Unit = {
    MoreRow(
        PageIcons.CrashReport,
        stringResource(Res.string.more_crash),
        stringResource(Res.string.more_crash_sub),
        MoreTags.CRASH_REPORT,
    ) { onOpen(MoreDestination.CrashReport) }
}

/** Settings, and what the user has set up or saved. */
@Composable
fun OwnThings(onOpen: (MoreDestination) -> Unit) = RowGroup(
    {
        MoreRow(
            PageIcons.Settings,
            stringResource(Res.string.settings_title),
            stringResource(Res.string.more_settings_sub),
            MoreTags.SETTINGS,
        ) { onOpen(MoreDestination.Settings) }
    },
    {
        MoreRow(
            PageIcons.Shortcuts,
            stringResource(Res.string.more_shortcuts),
            stringResource(Res.string.more_shortcuts_sub),
            MoreTags.SHORTCUTS,
        ) { onOpen(MoreDestination.Shortcuts) }
    },
    {
        MoreRow(
            PageIcons.Reminder,
            stringResource(Res.string.reminder_title),
            stringResource(Res.string.more_reminder_sub),
            MoreTags.REMINDER,
        ) { onOpen(MoreDestination.Reminder) }
    },
    {
        MoreRow(
            PageIcons.Backup,
            stringResource(Res.string.more_backup),
            stringResource(Res.string.more_backup_sub),
            MoreTags.BACKUP,
        ) { onOpen(MoreDestination.Backup) }
    },
    {
        MoreRow(
            PageIcons.Cleanup,
            stringResource(Res.string.more_cleanup),
            stringResource(Res.string.more_cleanup_sub),
            MoreTags.CLEANUP,
        ) { onOpen(MoreDestination.Cleanup) }
    },
)

@Composable
fun AboutTheApp(version: String, onOpen: (MoreDestination) -> Unit) = RowGroup(
    {
        MoreRow(
            PageIcons.Privacy,
            stringResource(Res.string.more_privacy),
            stringResource(Res.string.more_privacy_sub),
            MoreTags.PRIVACY,
        ) { onOpen(MoreDestination.Privacy) }
    },
    {
        MoreRow(
            PageIcons.About,
            stringResource(Res.string.more_about),
            stringResource(Res.string.more_version, version),
            MoreTags.ABOUT,
        ) { onOpen(MoreDestination.About) }
    },
    {
        MoreRow(PageIcons.Licences, stringResource(Res.string.more_licences), null) {
            onOpen(MoreDestination.Licenses)
        }
    },
)

/** Blank lines to write in, then the app/device [details] (the `feedback_details` string). */
internal fun feedbackBody(details: String): String = "\n\n\n—\n$details"

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val actions = rememberPlatformActions()
    PageScaffold(title = stringResource(Res.string.more_privacy), onBack = onBack) {
        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().testTag(MoreTags.PRIVACY_TEXT),
        ) {
            item {
                Text(
                    stringResource(Res.string.privacy_updated, AppInfo.PRIVACY_UPDATED),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(privacyPolicy) { section ->
                val body = section.arg?.let { stringResource(section.body, it) } ?: stringResource(section.body)
                Section(stringResource(section.title), body)
            }
            item {
                Text(
                    stringResource(Res.string.privacy_read_online),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clickable { actions.openUrl(AppInfo.PRIVACY_URL) }.padding(vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val actions = rememberPlatformActions()
    PageScaffold(title = stringResource(Res.string.more_about), onBack = onBack) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        ) {
            Spacer(Modifier.height(24.dp))
            PageIcon(TileIcons.Lotus, Modifier.size(64.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(Res.string.more_version, actions.appVersion),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(MoreTags.VERSION),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(Res.string.about_tagline),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.about_description),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(Res.string.about_made_by, AppInfo.DEVELOPER),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                AppInfo.SUPPORT_EMAIL,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(Res.string.about_health, stringResource(Res.string.app_name)),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    PageScaffold(title = stringResource(Res.string.more_licences), onBack = onBack) {
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(
                    stringResource(Res.string.licences_intro, stringResource(Res.string.app_name)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            items(libraries) { lib ->
                Section(lib.name, stringResource(Res.string.library_line, lib.owner, lib.license))
            }
            item {
                Text(
                    stringResource(Res.string.licences_apache),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** One row of a [RowGroup]. An arrow at its end shows that it [leadsToPage]. */
@Composable
internal fun MoreRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    tag: String = "",
    leadsToPage: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(tag),
    ) {
        PageIcon(icon, Modifier.size(28.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let { SmallHint(it) }
        }
        if (leadsToPage) {
            Icon(
                PranaIcons.ChevronRight,
                contentDescription = null,
                Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

@Composable
fun Section(title: String, body: String) {
    Column {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}

object MoreTags {
    const val LIST = "more_list"
    const val FEEDBACK = "more_feedback"
    const val CRASH_REPORT = "more_crash_report"
    const val PRIVACY = "more_privacy"
    const val BACKUP = "more_backup"
    const val CLEANUP = "more_cleanup"
    const val SETTINGS = "more_settings"
    const val SHORTCUTS = "more_shortcuts"
    const val SHORTCUTS_SWITCH = "settings_shortcuts"
    const val LANGUAGE = "more_language"
    const val REMINDER = "more_reminder"
    const val ABOUT = "more_about"
    const val PRIVACY_TEXT = "privacy_text"
    const val VERSION = "about_version"
}
