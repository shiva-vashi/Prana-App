package com.shivavashi.prana.feature.settings

import android.app.Application
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/** The More, Privacy, About and Licences pages: their links, and the texts Google Play asks for. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class MoreScreensTest {

    private fun nextIntent(): Intent = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity

    @Test
    fun more_feedbackOpensEmailDraft() = runComposeUiTest {
        setContent { MoreScreen(onBack = {}, onOpen = {}) }
        onNodeWithTag(MoreTags.FEEDBACK).performClick()
        val intent = nextIntent()
        assertEquals(Intent.ACTION_SENDTO, intent.action)
        assertEquals(arrayOf(AppInfo.SUPPORT_EMAIL).toList(), intent.getStringArrayExtra(Intent.EXTRA_EMAIL)!!.toList())
    }

    @Test
    fun more_checkForUpdatesOpensPlayStore() = runComposeUiTest {
        setContent { MoreScreen(onBack = {}, onOpen = {}) }
        onNodeWithText("Check for updates").performClick()
        assertEquals("market://details?id=${AppInfo.PACKAGE}", nextIntent().dataString)
    }

    @Test
    fun more_shareSendsPlayLink() = runComposeUiTest {
        setContent { MoreScreen(onBack = {}, onOpen = {}) }
        onNodeWithText("Share ${AppInfo.NAME}").performClick()
        val send = nextIntent().getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(
            "${AppInfo.NAME} — A simple, private japa counter. Download it here: ${AppInfo.PLAY_URL}",
            send.getStringExtra(Intent.EXTRA_TEXT),
        )
    }

    @Test
    fun more_rowsOpenTheirPages() = runComposeUiTest {
        val opened = mutableListOf<MoreDestination>()
        setContent { MoreScreen(onBack = {}, onOpen = { opened += it }, hasCrashReport = true) }
        onNodeWithTag(MoreTags.CRASH_REPORT).performClick()
        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasTestTag(MoreTags.SETTINGS))
        onNodeWithTag(MoreTags.SETTINGS).performClick()
        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasTestTag(MoreTags.SHORTCUTS))
        onNodeWithTag(MoreTags.SHORTCUTS).performClick()
        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasTestTag(MoreTags.REMINDER))
        onNodeWithTag(MoreTags.REMINDER).performClick()
        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasTestTag(MoreTags.BACKUP))
        onNodeWithTag(MoreTags.BACKUP).performClick()
        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasTestTag(MoreTags.CLEANUP))
        onNodeWithTag(MoreTags.CLEANUP).performClick()
        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasTestTag(MoreTags.PRIVACY))
        onNodeWithTag(MoreTags.PRIVACY).performClick()
        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasTestTag(MoreTags.ABOUT))
        onNodeWithTag(MoreTags.ABOUT).performClick()
        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasText("Open-source licences"))
        onNodeWithText("Open-source licences").performClick()
        assertEquals(MoreDestination.entries.toList(), opened)
    }

    @Test
    fun more_withoutACrash_hasNoCrashReportRow() = runComposeUiTest {
        setContent { MoreScreen(onBack = {}, onOpen = {}) }
        onNodeWithTag(MoreTags.CRASH_REPORT).assertDoesNotExist()
    }

    @Test
    fun privacy_readOnlineOpensTheWebPage() = runComposeUiTest {
        setContent { PrivacyScreen(onBack = {}) }
        onNodeWithTag(MoreTags.PRIVACY_TEXT).performScrollToNode(hasText("Read online"))
        onNodeWithText("Read online").performClick()
        assertEquals(AppInfo.PRIVACY_URL, nextIntent().dataString)
    }

    @Test
    fun privacy_tellsHowLongDataIsKeptAndHowItIsProtected() = runComposeUiTest {
        setContent { PrivacyScreen(onBack = {}) }
        listOf("How long data is kept", "How your data is protected").forEach { title ->
            onNodeWithTag(MoreTags.PRIVACY_TEXT).performScrollToNode(hasText(title))
            onNodeWithText(title).assertIsDisplayed()
        }
    }

    @Test
    fun about_healthNoteCanBeReachedOnASmallScreen() = runComposeUiTest {
        setContent { Box(Modifier.size(320.dp, 240.dp)) { AboutScreen(onBack = {}) } }
        onNodeWithText("not a medical device", substring = true).performScrollTo().assertIsDisplayed()
        onNodeWithText("consult a healthcare professional", substring = true).assertIsDisplayed()
    }

    @Test
    fun licences_listEveryLibraryAndTheLicence() = runComposeUiTest {
        setContent { LicensesScreen(onBack = {}) }
        onNodeWithText(libraries.first().name).assertExists()
        onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("Apache License 2.0: https://www.apache.org/licenses/LICENSE-2.0"))
    }
}
