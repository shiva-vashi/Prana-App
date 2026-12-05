@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.counter.more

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** Where each More row leads. */
enum class MoreDestination { Privacy, About, Licenses }

/** The "More" page: feedback, rate, share, privacy, about, licences. */
@Composable
fun MoreScreen(onBack: () -> Unit, onOpen: (MoreDestination) -> Unit) {
    val actions = rememberPlatformActions()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    PageScaffold(title = "More", onBack = onBack, snackbar = snackbar) {
        LazyColumn(Modifier.fillMaxSize().testTag(MoreTags.LIST)) {
            item {
                MoreRow("✉", "Send feedback", "Report a problem or suggest an idea", MoreTags.FEEDBACK) {
                    val sent = actions.sendEmail(
                        to = AppInfo.SUPPORT_EMAIL,
                        subject = "${AppInfo.NAME} feedback (v${actions.appVersion})",
                        body = feedbackBody(actions),
                    )
                    if (!sent) {
                        scope.launch { snackbar.showSnackbar("No email app found. Write to ${AppInfo.SUPPORT_EMAIL}") }
                    }
                }
            }
            item {
                MoreRow("⇩", "Check for updates", "Get the newest version from GitHub") {
                    actions.openUrl(AppInfo.RELEASES_URL)
                }
            }
            item {
                MoreRow("↗", "Share ${AppInfo.NAME}", "Send the app to a friend") {
                    actions.shareText("${AppInfo.NAME} — ${AppInfo.TAGLINE} Download it here: ${AppInfo.RELEASES_URL}")
                }
            }
            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item {
                MoreRow("🔒", "Privacy policy", "Your data stays on your phone", MoreTags.PRIVACY) {
                    onOpen(MoreDestination.Privacy)
                }
            }
            item {
                MoreRow("ⓘ", "About", "Version ${actions.appVersion}", MoreTags.ABOUT) { onOpen(MoreDestination.About) }
            }
            item { MoreRow("⚖", "Open-source licences", null) { onOpen(MoreDestination.Licenses) } }
        }
    }
}

internal fun feedbackBody(actions: PlatformActions): String =
    "\n\n\n—\nApp: ${AppInfo.NAME} ${actions.appVersion}\nDevice: ${actions.deviceInfo}\n" +
        "(You can delete these details before sending.)"

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val actions = rememberPlatformActions()
    PageScaffold(title = "Privacy policy", onBack = onBack) {
        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().testTag(MoreTags.PRIVACY_TEXT),
        ) {
            item {
                Text(
                    "Last updated ${AppInfo.PRIVACY_UPDATED}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(privacyPolicy) { section -> Section(section.title, section.body) }
            item {
                Text(
                    "Read online",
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
    PageScaffold(title = "About", onBack = onBack) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().padding(32.dp),
        ) {
            Spacer(Modifier.height(24.dp))
            Text("🪷", style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(8.dp))
            Text(AppInfo.NAME, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Version ${actions.appVersion}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(MoreTags.VERSION),
            )
            Spacer(Modifier.height(16.dp))
            Text(AppInfo.TAGLINE, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                "Count japa, set goals, and track shared targets with groups. " +
                    "Works fully offline — nothing leaves your phone.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            Text("Made by ${AppInfo.DEVELOPER}", style = MaterialTheme.typography.bodyMedium)
            Text(
                AppInfo.SUPPORT_EMAIL,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    PageScaffold(title = "Open-source licences", onBack = onBack) {
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(
                    "${AppInfo.NAME} is built with these open-source libraries. Thank you to their authors.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            items(libraries) { lib -> Section(lib.name, "${lib.owner} · ${lib.license}") }
            item {
                Text(
                    "Apache License 2.0: https://www.apache.org/licenses/LICENSE-2.0",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PageScaffold(
    title: String,
    onBack: () -> Unit,
    snackbar: SnackbarHostState? = null,
    content: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = "Back" }) {
                        Text("←", style = MaterialTheme.typography.titleLarge)
                    }
                },
            )
        },
        snackbarHost = { snackbar?.let { SnackbarHost(it) } },
    ) { padding -> Column(Modifier.padding(padding)) { content() } }
}

@Composable
private fun MoreRow(icon: String, title: String, subtitle: String?, tag: String = "", onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag(tag),
    ) {
        Text(icon, style = MaterialTheme.typography.titleLarge, modifier = Modifier.width(40.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Section(title: String, body: String) {
    Column {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}

object MoreTags {
    const val LIST = "more_list"
    const val FEEDBACK = "more_feedback"
    const val PRIVACY = "more_privacy"
    const val ABOUT = "more_about"
    const val PRIVACY_TEXT = "privacy_text"
    const val VERSION = "about_version"
}
