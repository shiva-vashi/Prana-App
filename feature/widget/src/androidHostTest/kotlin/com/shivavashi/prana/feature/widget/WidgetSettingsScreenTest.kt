package com.shivavashi.prana.feature.widget

import android.app.Application
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Gita widget page shows the verse and sends each choice as an intent. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class WidgetSettingsScreenTest {

    private val verse = GitaVerse(2, 47, "You have a right to your actions.", "On duty.", "karmaṇi — in action")

    @Test
    fun preview_showsOnlyTheChosenParts() = runComposeUiTest {
        setContent {
            WidgetSettingsScreen(
                state = WidgetSettingsState(verse = verse, isLoadingVerse = false),
                onIntent = {},
                onBack = {},
            )
        }
        onNodeWithText("Bhagavad Gita 2.47").assertExists()
        onNodeWithText(verse.translation).assertExists()
        onNodeWithText(verse.explanation).assertDoesNotExist()
        onNodeWithText(verse.wordMeanings).assertDoesNotExist()
    }

    @Test
    fun preview_withoutReference_showsPlainTitleAndNotes() = runComposeUiTest {
        val settings = GitaWidgetSettings(showReference = false, showExplanation = true, showWordMeanings = true)
        setContent {
            WidgetSettingsScreen(
                state = WidgetSettingsState(settings = settings, verse = verse, isLoadingVerse = false),
                onIntent = {},
                onBack = {},
            )
        }
        onNodeWithText("Bhagavad Gita").assertExists()
        onNodeWithText(verse.explanation).assertExists()
        onNodeWithText(verse.wordMeanings).assertExists()
    }

    @Test
    fun controls_sendIntents() = runComposeUiTest {
        val sent = mutableListOf<WidgetSettingsIntent>()
        setContent {
            WidgetSettingsScreen(
                state = WidgetSettingsState(verse = verse, isLoadingVerse = false, canAddToHomeScreen = true),
                onIntent = { sent += it },
                onBack = {},
            )
        }
        onNodeWithTag(WidgetTags.NEXT).performClick()
        onNodeWithTag(WidgetTags.ADD).performClick()
        onNodeWithTag(WidgetTags.THEME_PREFIX + WidgetTheme.SYSTEM.name).assertIsSelected()
        onNodeWithTag(WidgetTags.THEME_PREFIX + WidgetTheme.DARK.name).performClick()

        val explanation = WidgetTags.SHOW_PREFIX + DisplayField.EXPLANATION.name
        onNodeWithTag(WidgetTags.LIST).performScrollToNode(hasTestTag(explanation))
        onNodeWithTag(WidgetTags.SHOW_PREFIX + DisplayField.TRANSLATION.name).assertIsOn()
        onNodeWithTag(explanation).assertIsOff()
        onNodeWithTag(explanation).performClick()

        val daily = WidgetTags.INTERVAL_PREFIX + RefreshInterval.DAILY.name
        onNodeWithTag(WidgetTags.LIST).performScrollToNode(hasTestTag(daily))
        onNodeWithTag(daily).performClick()

        assertEquals(
            listOf(
                WidgetSettingsIntent.NextVerse,
                WidgetSettingsIntent.AddToHomeScreen,
                WidgetSettingsIntent.SetTheme(WidgetTheme.DARK),
                WidgetSettingsIntent.SetShown(DisplayField.EXPLANATION, true),
                WidgetSettingsIntent.SetInterval(RefreshInterval.DAILY),
            ),
            sent,
        )
    }

    @Test
    fun aFailedSave_showsTheUsualMessage() = runComposeUiTest {
        setContent {
            WidgetSettingsScreen(
                state = WidgetSettingsState(verse = verse, isLoadingVerse = false, saveFailed = true),
                onIntent = {},
                onBack = {},
            )
        }
        onNodeWithText("Couldn't save — please try again.").assertExists()
    }

    @Test
    fun launcherWithoutPinning_showsHowToAddByHand() = runComposeUiTest {
        setContent {
            WidgetSettingsScreen(
                state = WidgetSettingsState(verse = verse, isLoadingVerse = false, canAddToHomeScreen = false),
                onIntent = {},
                onBack = {},
            )
        }
        onNodeWithTag(WidgetTags.ADD).assertDoesNotExist()
        onNodeWithText("To add it, touch and hold your home screen, tap Widgets, and find Prana.").assertExists()
    }
}
