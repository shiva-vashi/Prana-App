package com.shivavashi.prana.feature.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.edit
import androidx.core.view.children
import com.shivavashi.prana.model.WidgetButtons
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The widgets' buttons in a backup, and what a restore gives to the placed widgets and to those added later. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AndroidWidgetButtonsRepositoryTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val manager get() = AppWidgetManager.getInstance(context)
    private val choices get() = WidgetChoices(context)
    private val repository get() = AndroidWidgetButtonsRepository(context)

    private val lotus = WidgetButtons(listOf("LOTUS"), hasHomeShortcuts = false)
    private val japaAndHome = WidgetButtons(listOf("JAPA"), hasHomeShortcuts = true)
    private val silenceAndLotus = WidgetButtons(listOf("SILENCE", "LOTUS"), hasHomeShortcuts = false)
    private val default = WidgetButtons(listOf("JAPA", "BREATHE", "SILENCE"), hasHomeShortcuts = false)

    @BeforeTest
    fun addTheAppsActivity() {
        val launcher = ComponentName(context, "Launcher")
        val filter = IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        shadowOf(context.packageManager).apply {
            addActivityIfNotPresent(launcher)
            addIntentFilterForActivity(launcher, filter)
        }
    }

    /** As the user does; Android then asks for its first drawing. */
    private fun addWidget(): Int =
        shadowOf(manager).createWidget(ShortcutsWidget::class.java, R.layout.widget_shortcuts)

    private fun updateAll() = ShortcutsWidget().onUpdate(context, manager, ShortcutsWidget.placedIds(context))

    private fun labels(id: Int) = (shadowOf(manager).getViewFor(id) as ViewGroup).children
        .flatMap { row -> (row as ViewGroup).children }
        .map { button: View -> button.findViewById<TextView>(R.id.widget_label).text.toString() }
        .toList()

    @Test
    fun aBackup_hasEachPlacedWidgetByItsId_alsoOneWithTheDefaultButtons() {
        val (first, second, third) = List(3) { addWidget() }
        choices[third] = WidgetChoice(listOf(Shortcut.LOTUS))
        choices[first] = WidgetChoice(listOf(Shortcut.JAPA), hasHomeShortcuts = true)
        // Not placed, such as on a phone that Android restored without its widgets.
        choices[third + 50] = WidgetChoice(listOf(Shortcut.SANKALPA))
        assertEquals(listOf(japaAndHome, default, lotus), repository.placed())
        assertEquals(WidgetChoices.DEFAULT, choices[second])
    }

    @Test
    fun withoutWidgets_thereIsNothingToBackUp() = assertEquals(emptyList(), repository.placed())

    @Test
    fun asManyWidgetsAsSaved_getTheirsInOrderAndAreDrawnAgain() {
        val (first, second) = List(2) { addWidget() }
        repository.restore(listOf(silenceAndLotus, lotus))
        assertEquals(listOf("Silence", "Lotus"), labels(first))
        assertEquals(listOf("Lotus"), labels(second))
        assertEquals(listOf(silenceAndLotus, lotus), repository.placed())
        assertEquals(listOf("Japa", "Breathe", "Silence"), labels(addWidget()))
    }

    @Test
    fun moreWidgetsThanSaved_keepTheirOwnButtons_alsoAfterTheNextUpdate() {
        val (first, second, third) = List(3) { addWidget() }
        choices[second] = WidgetChoice(listOf(Shortcut.SANKALPA))
        repository.restore(listOf(lotus))
        updateAll()
        assertEquals(listOf("Lotus"), labels(first))
        assertEquals(listOf("Sankalpa"), labels(second))
        assertEquals(listOf("Japa", "Breathe", "Silence"), labels(third))
    }

    @Test
    fun whatIsLeftOver_goesToTheNextWidgets_eachOnce() {
        val placed = addWidget()
        repository.restore(listOf(lotus, silenceAndLotus, japaAndHome))
        // Android asks for all of them again when the phone starts.
        updateAll()
        assertEquals(listOf(lotus), repository.placed())

        val second = addWidget()
        assertEquals(listOf("Silence", "Lotus"), labels(second))
        updateAll()
        val third = addWidget()
        val fourth = addWidget()
        updateAll()

        assertEquals(listOf(lotus, silenceAndLotus, japaAndHome, default), repository.placed())
        assertEquals(listOf("Lotus"), labels(placed))
        assertEquals(WidgetChoice(listOf(Shortcut.JAPA), hasHomeShortcuts = true), choices[third])
        assertEquals(WidgetChoices.DEFAULT, choices[fourth])
    }

    @Test
    fun aRemovedWidget_doesNotGiveItsRestoredButtonsBack() {
        repository.restore(listOf(lotus, silenceAndLotus))
        ShortcutsWidget().onDeleted(context, intArrayOf(addWidget()))
        assertEquals(listOf("Silence", "Lotus"), labels(addWidget()))
    }

    @Test
    fun aLaterRestore_replacesWhatAnEarlierOneLeft() {
        addWidget()
        repository.restore(listOf(lotus, silenceAndLotus))
        repository.restore(listOf(silenceAndLotus))
        assertEquals(listOf("Japa", "Breathe", "Silence"), labels(addWidget()))
    }

    @Test
    fun afterAReset_everyWidgetHasTheFirstButtons_alsoOneAddedLater() {
        val placed = addWidget()
        repository.restore(listOf(lotus, silenceAndLotus))
        repository.reset()
        assertEquals(listOf("Japa", "Breathe", "Silence"), labels(placed))
        assertEquals(listOf("Japa", "Breathe", "Silence"), labels(addWidget()))
        assertEquals(listOf(default, default), repository.placed())
    }

    @Test
    fun aNameThisVersionDoesNotKnow_isKeptButNotShown() {
        val (first, second) = List(2) { addWidget() }
        val mixed = WidgetButtons(listOf("LATER_PAGE", "LOTUS"), hasHomeShortcuts = false)
        val unknown = WidgetButtons(listOf("LATER_PAGE"), hasHomeShortcuts = false)
        repository.restore(listOf(mixed, unknown))
        assertEquals(listOf("Lotus"), labels(first))
        assertEquals(listOf("Japa", "Breathe", "Silence"), labels(second))
        assertEquals(listOf(mixed, unknown), repository.placed())
    }

    @Test
    fun homesShortcuts_keepTheirPlace_alsoAfterANameThisVersionDoesNotKnow() {
        val id = addWidget()
        val between = WidgetButtons(listOf("LATER_PAGE", "LOTUS", "JAPA"), hasHomeShortcuts = true, homeShortcutsAt = 2)
        repository.restore(listOf(between))
        assertEquals(listOf(between), repository.placed())
        assertEquals(WidgetChoice(listOf(Shortcut.LOTUS, Shortcut.JAPA), true, homeShortcutsAt = 1), choices[id])
    }

    /** They are the widget's own words for Home's shortcuts, which can show the names of the user's counts. */
    @Test
    fun aSectionNamedLikeHomesShortcuts_doesNotTurnThemOn() {
        val id = addWidget()
        val names = listOf("HOME_SHORTCUTS", "HOME_SHORTCUTS_HERE")
        repository.restore(listOf(WidgetButtons(names, hasHomeShortcuts = false)))
        assertEquals(WidgetChoices.DEFAULT, choices[id])
        assertEquals(listOf(default), repository.placed())
    }

    @Test
    fun aChoiceFromBeforeTheOrder_isBackedUpAndReplaced() {
        val id = addWidget()
        context.getSharedPreferences("widget_shortcuts", Context.MODE_PRIVATE)
            .edit { putStringSet("$id", setOf("LOTUS", "SILENCE")) }
        assertEquals(listOf(silenceAndLotus), repository.placed())
        repository.restore(listOf(lotus))
        assertEquals(listOf(lotus), repository.placed())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun onlyAPlacedWidget_countsAsShowingHomesShortcuts() = runTest(UnconfinedTestDispatcher()) {
        val shown = mutableListOf<Boolean>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            choices.observeHomeShortcutsShown().toList(shown)
        }
        repository.restore(listOf(japaAndHome))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(listOf(false), shown)

        addWidget()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(listOf(false, true), shown)
    }

    /** Files already saved hold these names, so they can never change. */
    @Test
    fun theSectionsKeepTheirNames() =
        assertEquals(listOf("JAPA", "SANKALPA", "BREATHE", "SILENCE", "LOTUS"), Shortcut.entries.map { it.name })
}
