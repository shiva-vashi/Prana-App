package com.shivavashi.prana.feature.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.view.children
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The shortcuts widget as the launcher draws it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ShortcutsWidgetTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val launcher get() = ComponentName(context, "Launcher")

    @BeforeTest
    fun addTheAppsActivity() {
        val filter = IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        shadowOf(context.packageManager).apply {
            addActivityIfNotPresent(launcher)
            addIntentFilterForActivity(launcher, filter)
        }
    }

    private fun drawn(shortcuts: Set<Shortcut> = Shortcut.entries.toSet()): ViewGroup =
        ShortcutsWidget.views(context, shortcuts).apply(context, FrameLayout(context)) as ViewGroup

    private fun labels(widget: View) =
        (widget as ViewGroup).children.map { it.findViewById<TextView>(R.id.widget_label).text.toString() }.toList()

    @Test
    fun eachButton_opensTheAppAtItsSection() {
        val buttons = drawn().children.toList()
        assertEquals(Shortcut.entries.size, buttons.size)
        buttons.zip(Shortcut.entries).forEach { (button, shortcut) ->
            button.performClick()
            val intent = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
            assertEquals(launcher, intent.component)
            assertEquals(shortcut, intent.shortcut())
        }
    }

    @Test
    fun onlyTheChosenButtonsShow_inTheOrderOfHome() {
        assertEquals(listOf("Sankalpa", "Lotus"), labels(drawn(setOf(Shortcut.LOTUS, Shortcut.SANKALPA))))
    }

    @Test
    fun thePickersPreview_showsTheDefaultButtons() {
        val preview = LayoutInflater.from(context).inflate(R.layout.widget_shortcuts, null) as ViewGroup
        val buttons = preview.children.map { button ->
            (button as ViewGroup).children.map { (it as TextView).text.toString() }.toList()
        }
        val expected = Shortcut.entries.filter { it in WidgetChoices.DEFAULT }
            .map { listOf(it.emoji, context.getString(it.label)) }
        assertEquals(expected, buttons.toList())
    }

    @Test
    fun eachPlacedWidget_showsItsOwnChoice() {
        val manager = shadowOf(AppWidgetManager.getInstance(context))
        val (first, second) = manager.createWidgets(ShortcutsWidget::class.java, R.layout.widget_shortcuts, 2)
        WidgetChoices(context)[second] = setOf(Shortcut.LOTUS)
        ShortcutsWidget.refresh(context)
        assertEquals(listOf("Japa", "Breathe", "Silence"), labels(manager.getViewFor(first)))
        assertEquals(listOf("Lotus"), labels(manager.getViewFor(second)))
    }

    @Test
    fun aRemovedWidget_leavesNoChoiceBehind() {
        val choices = WidgetChoices(context)
        choices[7] = setOf(Shortcut.LOTUS)
        ShortcutsWidget().onDeleted(context, intArrayOf(7))
        assertEquals(WidgetChoices.DEFAULT, choices[7])
    }

    @Test
    fun aRestoredPhone_movesTheChoicesToTheNewIds_evenWhenTheyOverlap() {
        val choices = WidgetChoices(context)
        choices[1] = setOf(Shortcut.JAPA)
        choices[2] = setOf(Shortcut.LOTUS)
        ShortcutsWidget().onRestored(context, intArrayOf(1, 2), intArrayOf(2, 3))
        assertEquals(WidgetChoices.DEFAULT, choices[1])
        assertEquals(setOf(Shortcut.JAPA), choices[2])
        assertEquals(setOf(Shortcut.LOTUS), choices[3])
    }

    @Test
    fun anyOtherIntent_asksForNoShortcut() {
        assertNull(Intent(Intent.ACTION_MAIN).shortcut())
        assertNull(Intent().shortcut())
    }

    @Test
    @Config(qualifiers = "hi")
    fun texts_areInTheAppsLanguage() {
        assertEquals(listOf("जप", "संकल्प", "श्वास", "मौन", "कमल"), labels(drawn()))
    }

    @Test
    fun aNewLanguage_redrawsThePlacedWidget() {
        val manager = shadowOf(AppWidgetManager.getInstance(context))
        val id = manager.createWidget(ShortcutsWidget::class.java, R.layout.widget_shortcuts)
        RuntimeEnvironment.setQualifiers("+hi")
        ShortcutsWidget().onReceive(context, Intent(Intent.ACTION_LOCALE_CHANGED))
        assertEquals(listOf("जप", "श्वास", "मौन"), labels(manager.getViewFor(id)))
    }
}
