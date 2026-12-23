package com.shivavashi.prana.feature.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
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

    private fun drawn(): View = ShortcutsWidget.views(context).apply(context, FrameLayout(context))

    private fun label(view: View, id: Int) = view.findViewById<TextView>(id).text.toString()

    @Test
    fun eachButton_opensTheAppAtItsSection() {
        val view = drawn()
        val buttons = mapOf(
            R.id.widget_japa to Shortcut.JAPA,
            R.id.widget_silence to Shortcut.SILENCE,
            R.id.widget_breathe to Shortcut.BREATHE,
        )
        buttons.forEach { (id, shortcut) ->
            view.findViewById<View>(id).performClick()
            val intent = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
            assertEquals(launcher, intent.component)
            assertEquals(shortcut, intent.shortcut())
        }
    }

    @Test
    fun anyOtherIntent_asksForNoShortcut() {
        assertNull(Intent(Intent.ACTION_MAIN).shortcut())
        assertNull(Intent().shortcut())
    }

    @Test
    @Config(qualifiers = "hi")
    fun texts_areInTheAppsLanguage() {
        val view = drawn()
        assertEquals("जप", label(view, R.id.widget_japa_label))
        assertEquals("मौन", label(view, R.id.widget_silence_label))
    }

    @Test
    fun aNewLanguage_redrawsThePlacedWidget() {
        val manager = shadowOf(AppWidgetManager.getInstance(context))
        val id = manager.createWidget(ShortcutsWidget::class.java, R.layout.widget_shortcuts)
        RuntimeEnvironment.setQualifiers("+hi")
        ShortcutsWidget().onReceive(context, Intent(Intent.ACTION_LOCALE_CHANGED))
        assertEquals("मौन", label(manager.getViewFor(id), R.id.widget_silence_label))
    }
}
