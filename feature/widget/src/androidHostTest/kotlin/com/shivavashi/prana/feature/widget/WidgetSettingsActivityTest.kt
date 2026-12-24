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
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runEmptyComposeUiTest
import com.shivavashi.prana.designsystem.OrderListTags
import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutName
import com.shivavashi.prana.model.WidgetButtons
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Choosing the widget's buttons, as the launcher opens it. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class WidgetSettingsActivityTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val home = MutableStateFlow(emptyList<AppShortcut>())

    @BeforeTest
    fun startGraph() {
        startKoin { modules(module { single { HomeShortcutsSource { home } } }) }
    }

    @AfterTest
    fun stopGraph() = stopKoin()

    private fun onHome(id: String) = AppShortcut(id, PageIcons.Japa, ShortcutName.Own("Name $id"), route = id)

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
    fun aSectionThatHomesShortcutsOpen_saysSoWhileTheyAreTicked_andIsStillSaved() = runEmptyComposeUiTest {
        home.value = listOf(onHome("silence"), onHome("breathe:OM"))
        val id = placedWidget()
        val note = context.getString(R.string.widget_already_in_home)
        val orderHint = context.getString(R.string.widget_order_covered)
        open(id).use {
            row(Shortcut.SILENCE).assertTextEquals("Silence")
            onNodeWithText(orderHint).assertDoesNotExist()

            click(WidgetTags.HOME_SHORTCUTS)
            row(Shortcut.SILENCE).assertIsOn().assertTextEquals("Silence", note)
            row(Shortcut.BREATHE).assertTextEquals("Breathe")
            onNodeWithText(orderHint).assertExists()

            click(WidgetTags.HOME_SHORTCUTS)
            row(Shortcut.SILENCE).assertTextEquals("Silence")
            onNodeWithText(orderHint).assertDoesNotExist()

            click(WidgetTags.HOME_SHORTCUTS)
            click(WidgetTags.SAVE)
        }
        val expected = WidgetChoice(WidgetChoices.DEFAULT.sections, hasHomeShortcuts = true)
        assertEquals(expected, WidgetChoices(context)[id])
    }

    @Test
    fun theOrderHint_isOnlyThereForATickedSection() = runEmptyComposeUiTest {
        home.value = listOf(onHome("lotus"))
        val note = context.getString(R.string.widget_already_in_home)
        open(placedWidget()).use {
            click(WidgetTags.HOME_SHORTCUTS)
            row(Shortcut.LOTUS).assertIsOff().assertTextEquals("Lotus", note)
            onNodeWithText(context.getString(R.string.widget_order_covered)).assertDoesNotExist()
        }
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
    fun aNewWidget_opensWithTheButtonsThatARestoreLeft_evenBeforeItsFirstUpdate() = runEmptyComposeUiTest {
        val id = placedWidget()
        val left = WidgetChoice(listOf(Shortcut.LOTUS), hasHomeShortcuts = true)
        // No widget was placed at the time of the restore.
        WidgetChoices(context).restore(listOf(WidgetButtons(listOf("LOTUS"), hasHomeShortcuts = true))) { intArrayOf() }
        open(id).use {
            onNodeWithTag(WidgetTags.HOME_SHORTCUTS).assertIsOn()
            row(Shortcut.LOTUS).assertIsOn()
            row(Shortcut.JAPA).assertIsOff()
            click(WidgetTags.CANCEL)
        }
        assertEquals(left, WidgetChoices(context)[id])
    }

    @Test
    fun anIdThatIsNotAPlacedWidget_closesAtOnce() {
        open(id = 99).use { assertTrue(it.get().isFinishing) }
    }
}
