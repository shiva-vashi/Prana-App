package com.shivavashi.prana.feature.widget

import android.app.Activity
import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runEmptyComposeUiTest
import com.shivavashi.prana.designsystem.OrderListTags
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Choosing the widget's buttons, as the launcher opens it. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class WidgetSettingsActivityTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private fun placedWidget() = shadowOf(AppWidgetManager.getInstance(context))
        .createWidget(ShortcutsWidget::class.java, R.layout.widget_shortcuts)

    private fun open(id: Int): ActivityController<WidgetSettingsActivity> = Robolectric.buildActivity(
        WidgetSettingsActivity::class.java,
        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
    ).setup()

    private fun result(settings: ActivityController<WidgetSettingsActivity>) = shadowOf(settings.get())

    private fun ComposeUiTest.row(shortcut: Shortcut) = onNodeWithTag(WidgetTags.shortcut(shortcut))

    private fun ComposeUiTest.click(tag: String) {
        onNodeWithTag(tag).performScrollTo().performClick()
    }

    @Test
    fun save_keepsTheChoiceOfThisWidget() = runEmptyComposeUiTest {
        val id = placedWidget()
        open(id).use { settings ->
            row(Shortcut.JAPA).assertIsOn()
            row(Shortcut.LOTUS).assertIsOff()
            click(WidgetTags.shortcut(Shortcut.JAPA))
            click(WidgetTags.shortcut(Shortcut.LOTUS))
            click(WidgetTags.SAVE)

            assertEquals(Activity.RESULT_OK, result(settings).resultCode)
            assertEquals(id, result(settings).resultIntent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0))
        }
        val expected = WidgetChoice(listOf(Shortcut.BREATHE, Shortcut.SILENCE, Shortcut.LOTUS))
        assertEquals(expected, WidgetChoices(context)[id])
    }

    @Test
    fun cancel_changesNothing() = runEmptyComposeUiTest {
        val id = placedWidget()
        open(id).use { settings ->
            click(WidgetTags.shortcut(Shortcut.LOTUS))
            click(WidgetTags.CANCEL)
            assertEquals(Activity.RESULT_CANCELED, result(settings).resultCode)
        }
        assertEquals(WidgetChoices.DEFAULT, WidgetChoices(context)[id])
    }

    @Test
    fun nothingTicked_cannotBeSaved() = runEmptyComposeUiTest {
        open(placedWidget()).use {
            WidgetChoices.DEFAULT.sections.forEach { click(WidgetTags.shortcut(it)) }
            onNodeWithTag(WidgetTags.SAVE).assertIsNotEnabled()
        }
    }

    @Test
    fun homesShortcuts_areOffAtFirst_andCanBeTheOnlyChoice() = runEmptyComposeUiTest {
        val id = placedWidget()
        open(id).use {
            onNodeWithTag(WidgetTags.HOME_SHORTCUTS).assertIsOff()
            click(WidgetTags.HOME_SHORTCUTS)
            WidgetChoices.DEFAULT.sections.forEach { click(WidgetTags.shortcut(it)) }
            click(WidgetTags.SAVE)
        }
        assertEquals(WidgetChoice(emptyList(), hasHomeShortcuts = true), WidgetChoices(context)[id])
    }

    @Test
    fun theOrder_isKept_andOneSectionAloneHasNone() = runEmptyComposeUiTest {
        val id = placedWidget()
        open(id).use {
            click(OrderListTags.UP_PREFIX + Shortcut.SILENCE.name)
            click(WidgetTags.SAVE)
        }
        assertEquals(listOf(Shortcut.JAPA, Shortcut.SILENCE, Shortcut.BREATHE), WidgetChoices(context)[id].sections)
        open(id).use {
            click(WidgetTags.shortcut(Shortcut.JAPA))
            click(WidgetTags.shortcut(Shortcut.SILENCE))
            onNodeWithTag(OrderListTags.UP_PREFIX + Shortcut.BREATHE.name).assertDoesNotExist()
        }
    }

    @Test
    fun turningThePhone_keepsTheTicks() = runEmptyComposeUiTest {
        open(placedWidget()).use { settings ->
            click(WidgetTags.shortcut(Shortcut.LOTUS))
            click(WidgetTags.HOME_SHORTCUTS)
            settings.recreate()
            onNodeWithTag(WidgetTags.HOME_SHORTCUTS).assertIsOn()
            row(Shortcut.LOTUS).assertIsOn()
        }
    }

    @Test
    fun anIdThatIsNotAPlacedWidget_closesAtOnce() {
        open(id = 99).use { assertTrue(it.get().isFinishing) }
    }
}
