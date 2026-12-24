package com.shivavashi.prana.feature.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Looper
import android.util.SizeF
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.edit
import androidx.core.graphics.alpha
import androidx.core.graphics.blue
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.get
import androidx.core.graphics.green
import androidx.core.graphics.red
import androidx.core.view.children
import com.shivavashi.prana.common.logging.DefaultLogger
import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutName
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The shortcuts widget as the launcher draws it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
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

    private fun drawn(
        choice: WidgetChoice = WidgetChoice(Shortcut.entries),
        home: List<HomeButton> = emptyList(),
        size: SizeF = SizeF(276f, 96f),
    ): ViewGroup =
        ShortcutsWidget.views(context, choice, home, listOf(size)).apply(context, FrameLayout(context)) as ViewGroup

    private val gayatri = HomeButton("count:7", PageIcons.Japa, "Gayatri")
    private val om = HomeButton("breathe:OM", PageIcons.Om, "Om")

    private fun buttons(widget: View) =
        (widget as ViewGroup).children.flatMap { row -> (row as ViewGroup).children }.toList()

    private fun label(button: View) = button.findViewById<TextView>(R.id.widget_label)

    private fun labels(widget: View) = buttons(widget).map { label(it).text.toString() }

    private fun buttonsPerRow(widget: View) =
        (widget as ViewGroup).children.map { (it as ViewGroup).childCount }.toList()

    @Test
    fun eachButton_opensTheAppAtItsSection() {
        val buttons = buttons(drawn())
        assertEquals(Shortcut.entries.size, buttons.size)
        buttons.zip(Shortcut.entries).forEach { (button, shortcut) ->
            button.performClick()
            val intent = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
            assertEquals(launcher, intent.component)
            assertEquals(shortcut, intent.shortcut())
        }
    }

    @Test
    fun onlyTheChosenButtonsShow_inTheUsersOrder() {
        val widget = drawn(WidgetChoice(listOf(Shortcut.LOTUS, Shortcut.SANKALPA)))
        assertEquals(listOf("Lotus", "Sankalpa"), labels(widget))
    }

    @Test
    fun homesShortcuts_comeBeforeTheSections() {
        val widget = drawn(WidgetChoice(listOf(Shortcut.LOTUS), hasHomeShortcuts = true), listOf(om, gayatri))
        assertEquals(listOf("Om", "Gayatri", "Lotus"), labels(widget))
    }

    @Test
    fun homesShortcuts_canBeBetweenTheSections_alsoWhenTheyHideOne() {
        val sections = listOf(Shortcut.LOTUS, Shortcut.JAPA, Shortcut.SANKALPA)
        val choice = WidgetChoice(sections, hasHomeShortcuts = true, homeShortcutsAt = 2)
        assertEquals(listOf("Lotus", "Japa", "Om", "Gayatri", "Sankalpa"), labels(drawn(choice, listOf(om, gayatri))))
        assertEquals(listOf("Japa", "Om", "Lotus pond", "Sankalpa"), labels(drawn(choice, listOf(om, lotus))))
    }

    private val lotus = HomeButton("lotus", PageIcons.Lotus, "Lotus pond")

    @Test
    fun aSectionThatHomesShortcutsOpen_isNotThereTwice() {
        val sections = listOf(Shortcut.LOTUS, Shortcut.SANKALPA)
        val widget = drawn(WidgetChoice(sections, hasHomeShortcuts = true), listOf(om, lotus))
        assertEquals(listOf("Om", "Lotus pond", "Sankalpa"), labels(widget))
    }

    @Test
    fun whenHomesShortcutsOpenEverySection_theyAreTheOnlyButtons() {
        val widget = drawn(WidgetChoice(listOf(Shortcut.LOTUS), hasHomeShortcuts = true), listOf(lotus))
        assertEquals(listOf("Lotus pond"), labels(widget))
    }

    @Test
    fun aSectionOnHomeToo_staysOnAWidgetWithoutHomesShortcuts() {
        assertEquals(listOf("Lotus"), labels(drawn(WidgetChoice(listOf(Shortcut.LOTUS)), listOf(lotus))))
    }

    @Test
    fun aShortcutToOnePartOfASection_doesNotReplaceTheSection() {
        val parts = listOf("breathe:EVEN", "breathe:BOX", "breathe:OM", "japa.last", "sankalpa:7")
        val covered = Shortcut.entries.filter { it.isCoveredBy(parts.toSet()) }
        assertEquals(emptyList(), covered)
    }

    @Test
    fun homesShortcutsAlone_areTheOnlyButtons() {
        val widget = drawn(WidgetChoice(emptyList(), hasHomeShortcuts = true), listOf(gayatri))
        assertEquals(listOf("Gayatri"), labels(widget))
    }

    @Test
    fun homesShortcuts_stayOffAWidgetThatDidNotAskForThem() {
        assertEquals(listOf("Lotus"), labels(drawn(WidgetChoice(listOf(Shortcut.LOTUS)), listOf(gayatri))))
    }

    @Test
    fun withoutAnyShortcutOnHome_aWidgetOfThoseAloneShowsTheDefaultSections() {
        val widget = drawn(WidgetChoice(emptyList(), hasHomeShortcuts = true))
        assertEquals(listOf("Japa", "Breathe", "Silence"), labels(widget))
    }

    @Test
    fun aHomeShortcut_opensTheAppWithItsId() {
        val widget = drawn(WidgetChoice(emptyList(), hasHomeShortcuts = true), listOf(om, gayatri))
        buttons(widget).last().performClick()
        val intent = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertEquals(launcher, intent.component)
        assertEquals(HomeShortcut("count:7"), intent.shortcut())
    }

    private fun onHome(id: String, name: String) = AppShortcut(
        id,
        PageIcons.Japa,
        ShortcutName.Own("On the page to choose"),
        route = id,
        homeName = ShortcutName.Own(name),
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun aPlacedWidget_followsHomesShortcuts_andForgetsThemWhenNoWidgetShowsThem() =
        runTest(UnconfinedTestDispatcher()) {
            val manager = shadowOf(AppWidgetManager.getInstance(context))
            val id = manager.createWidget(ShortcutsWidget::class.java, R.layout.widget_shortcuts)
            val choices = WidgetChoices(context)
            var reads = 0
            val home = MutableStateFlow(listOf(onHome("count:7", "Gayatri")))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                ShortcutsWidget.followHomeShortcuts(context, home.onStart { reads++ }, DefaultLogger())
            }
            assertEquals(0, reads)

            choices[id] = WidgetChoice(emptyList(), hasHomeShortcuts = true)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(listOf("Gayatri"), labels(manager.getViewFor(id)))
            home.value = listOf(onHome("count:7", "Savitri"))
            assertEquals(listOf("Savitri"), labels(manager.getViewFor(id)))

            choices[id] = WidgetChoice(listOf(Shortcut.LOTUS))
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(emptyList(), WidgetHomeShortcuts(context).buttons)
            assertEquals(1, reads)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun aSection_comesBackWhenItsShortcutLeavesHome() = runTest(UnconfinedTestDispatcher()) {
        val manager = shadowOf(AppWidgetManager.getInstance(context))
        val id = manager.createWidget(ShortcutsWidget::class.java, R.layout.widget_shortcuts)
        val choice = WidgetChoice(listOf(Shortcut.LOTUS), hasHomeShortcuts = true)
        WidgetChoices(context)[id] = choice
        val home = MutableStateFlow(listOf(onHome("count:7", "Gayatri"), onHome("lotus", "Lotus pond")))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            ShortcutsWidget.followHomeShortcuts(context, home, DefaultLogger())
        }
        assertEquals(listOf("Gayatri", "Lotus pond"), labels(manager.getViewFor(id)))

        home.value = home.value.take(1)
        assertEquals(listOf("Gayatri", "Lotus"), labels(manager.getViewFor(id)))
        assertEquals(choice, WidgetChoices(context)[id])
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun aPlacedWidget_followsAgainAfterAFailure() = runTest(UnconfinedTestDispatcher()) {
        val manager = shadowOf(AppWidgetManager.getInstance(context))
        val id = manager.createWidget(ShortcutsWidget::class.java, R.layout.widget_shortcuts)
        WidgetChoices(context)[id] = WidgetChoice(emptyList(), hasHomeShortcuts = true)
        var isBroken = true
        val home = flow {
            if (isBroken) error("broken")
            emit(listOf(onHome("count:7", "Gayatri")))
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            ShortcutsWidget.followHomeShortcuts(context, home, DefaultLogger())
        }
        assertEquals(emptyList(), WidgetHomeShortcuts(context).buttons)

        isBroken = false
        advanceTimeBy(1_100)
        assertEquals(listOf("Gayatri"), labels(manager.getViewFor(id)))
    }

    @Test
    fun thePickersPreview_showsTheDefaultButtons() {
        val preview = LayoutInflater.from(context).inflate(R.layout.widget_shortcuts, null)
        val buttons = buttons(preview).map { button ->
            val (icon, label) = (button as ViewGroup).children.toList()
            (icon as ImageView).drawable.toBitmap(ICON_SIZE, ICON_SIZE) to (label as TextView).text.toString()
        }
        val expected = Shortcut.entries.filter { it in WidgetChoices.DEFAULT.sections }
        assertEquals(expected.map { context.getString(it.label) }, buttons.map { (_, label) -> label })
        // The picker's drawings are files of their own.
        expected.zip(buttons).forEach { (section, button) ->
            assertTrue(isAlike(section.icon.toBitmap(ICON_SIZE), button.first), "$section has another icon")
        }
        assertFalse(isAlike(PageIcons.Japa.toBitmap(ICON_SIZE), PageIcons.Breathe.toBitmap(ICON_SIZE)))
    }

    /** Whether nearly the same pixels are drawn; the edges of a line may be a little lighter or darker. */
    private fun isAlike(one: Bitmap, other: Bitmap): Boolean {
        val pixels = (0..<ICON_SIZE).flatMap { x -> (0..<ICON_SIZE).map { y -> x to y } }
        val different = pixels.count { (x, y) -> difference(one[x, y], other[x, y]) > MAX_DIFFERENCE }
        assertTrue(pixels.any { (x, y) -> one[x, y].alpha > 0 })
        return different < pixels.size / 100
    }

    /** Of the colours as they show, so that a nearly clear pixel counts little. */
    private fun difference(one: Int, other: Int): Int {
        val shown = listOf(one, other).map { color ->
            listOf(255, color.red, color.green, color.blue).map { it * color.alpha / 255 }
        }
        return shown[0].zip(shown[1]).maxOf { (a, b) -> abs(a - b) }
    }

    @Test
    fun eachButton_showsItsOwnIcon_alsoWithoutItsName() {
        listOf(SizeF(276f, 96f), SizeF(50f, 50f)).forEach { size ->
            val drawings = buttons(drawn(size = size)).map { button ->
                val bitmap = button.findViewById<ImageView>(R.id.widget_icon).drawable.toBitmap()
                List(bitmap.width * bitmap.height) { bitmap[it % bitmap.width, it / bitmap.width] }
            }
            assertEquals(Shortcut.entries.size, drawings.toSet().size)
        }
    }

    @Test
    fun homesShortcuts_areReadBackAsTheyWereSaved() {
        val copy = WidgetHomeShortcuts(context)
        copy.buttons = listOf(om, gayatri)
        assertEquals(listOf(om, gayatri), copy.buttons)
    }

    @Test
    fun aShortcutThatAnEarlierVersionSavedWithAnEmoji_keepsItsNameAndGetsAStar() {
        context.getSharedPreferences("widget_home_shortcuts", Context.MODE_PRIVATE)
            .edit { putString("buttons", """[["count:7","\uD83D\uDCFF","Gayatri"]]""") }
        assertEquals(
            listOf(HomeButton("count:7", PageIcons.Shortcuts, "Gayatri")),
            WidgetHomeShortcuts(context).buttons,
        )
    }

    private val fiveOnHome = List(5) { HomeButton("count:$it", PageIcons.Japa, "Count $it") }

    /** The most there can be: a section isn't there if one of Home's shortcuts opens it. */
    @Test
    fun inTheSmallestWidget_tenButtonsAreIcons_thatStillSayTheirNameAndOpenTheirPage() {
        val everything = WidgetChoice(Shortcut.entries, hasHomeShortcuts = true)
        val buttons = buttons(drawn(everything, fiveOnHome, SizeF(50f, 50f)))
        val names = fiveOnHome.map { it.name } + Shortcut.entries.map { context.getString(it.label) }
        assertEquals(names, buttons.map { it.contentDescription })
        assertEquals(setOf(View.GONE), buttons.map { label(it).visibility }.toSet())
        val opened = buttons.map {
            it.performClick()
            shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity.shortcut()
        }
        assertEquals(fiveOnHome.map { HomeShortcut(it.id) } + Shortcut.entries, opened)
    }

    @Test
    fun aButtonWithItsName_hasNoDescriptionThatRepeatsIt() {
        val button = buttons(drawn()).first()
        assertEquals(View.VISIBLE, label(button).visibility)
        assertNull(button.contentDescription)
    }

    @Test
    fun aName_hasTwoLinesOnlyInAButtonThatIsHighEnough() {
        val sections = WidgetChoice(listOf(Shortcut.LOTUS))
        assertEquals(2, label(buttons(drawn(sections, size = SizeF(276f, 96f))).single()).maxLines)
        assertEquals(1, label(buttons(drawn(sections, size = SizeF(276f, 60f))).single()).maxLines)
    }

    private fun options(vararg sizes: SizeF) =
        Bundle().apply { putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, arrayListOf(*sizes)) }

    @Test
    fun aResize_redrawsThePlacedWidget() {
        val manager = AppWidgetManager.getInstance(context)
        val id = shadowOf(manager).createWidget(ShortcutsWidget::class.java, R.layout.widget_shortcuts)
        assertEquals(listOf(3), buttonsPerRow(shadowOf(manager).getViewFor(id)))

        val narrow = options(SizeF(84f, 416f))
        manager.updateAppWidgetOptions(id, narrow)
        ShortcutsWidget().onAppWidgetOptionsChanged(context, manager, id, narrow)

        val widget = shadowOf(manager).getViewFor(id)
        assertEquals(listOf(1, 1, 1), buttonsPerRow(widget))
        assertEquals(listOf("Japa", "Breathe", "Silence"), labels(widget))
    }

    @Test
    fun theSizes_areThoseOfTheLauncher_eachOnce() {
        val upright = SizeF(179f, 416f)
        val turned = SizeF(320f, 180f)
        assertEquals(listOf(upright, turned), widgetSizes(options(upright, turned, upright)))
    }

    @Test
    fun moreSizesThanAWidgetCanHave_areCutOff() {
        val sizes = widgetSizes(options(*Array(20) { SizeF(100f + it, 100f) }))
        assertEquals(16, sizes.size)
        ShortcutsWidget.views(context, WidgetChoices.DEFAULT, emptyList(), sizes)
    }

    @Test
    fun aLauncherThatTellsOnlyTheRange_givesOneSizeUprightAndOneOnItsSide() {
        val range = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 320)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 60)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 100)
        }
        assertEquals(listOf(SizeF(180f, 100f), SizeF(320f, 60f)), widgetSizes(range))
    }

    @Test
    fun aLauncherThatTellsNoSize_getsTheDefaultButtonsInARow() {
        assertEquals(1, widgetSizes(Bundle()).size)
        assertEquals(widgetSizes(Bundle()), widgetSizes(options()))
        val widget = drawn(WidgetChoices.DEFAULT, size = widgetSizes(Bundle()).single())
        assertEquals(listOf(3), buttonsPerRow(widget))
    }

    @Test
    fun eachPlacedWidget_showsItsOwnChoice() {
        val manager = shadowOf(AppWidgetManager.getInstance(context))
        val (first, second) = manager.createWidgets(ShortcutsWidget::class.java, R.layout.widget_shortcuts, 2)
        WidgetChoices(context)[second] = WidgetChoice(listOf(Shortcut.LOTUS))
        ShortcutsWidget.refresh(context)
        assertEquals(listOf("Japa", "Breathe", "Silence"), labels(manager.getViewFor(first)))
        assertEquals(listOf("Lotus"), labels(manager.getViewFor(second)))
    }

    @Test
    fun aChoiceFromBeforeTheOrder_isInTheOrderOfHome() {
        val names = setOf("LOTUS", "HOME_SHORTCUTS", "SANKALPA")
        context.getSharedPreferences("widget_shortcuts", Context.MODE_PRIVATE).edit { putStringSet("7", names) }
        val expected = WidgetChoice(listOf(Shortcut.SANKALPA, Shortcut.LOTUS), hasHomeShortcuts = true)
        assertEquals(expected, WidgetChoices(context)[7])
    }

    @Test
    fun homesShortcuts_fromBeforeTheyCouldBeMoved_stayFirst() {
        context.getSharedPreferences("widget_shortcuts", Context.MODE_PRIVATE)
            .edit { putString("7", "SANKALPA LOTUS HOME_SHORTCUTS") }
        val expected = WidgetChoice(listOf(Shortcut.SANKALPA, Shortcut.LOTUS), hasHomeShortcuts = true)
        assertEquals(expected, WidgetChoices(context)[7])
    }

    @Test
    fun aRemovedWidget_leavesNoChoiceBehind() {
        val choices = WidgetChoices(context)
        choices[7] = WidgetChoice(listOf(Shortcut.LOTUS))
        ShortcutsWidget().onDeleted(context, intArrayOf(7))
        assertEquals(WidgetChoices.DEFAULT, choices[7])
    }

    @Test
    fun aRestoredPhone_movesTheChoicesToTheNewIds_evenWhenTheyOverlap() {
        val choices = WidgetChoices(context)
        choices[1] = WidgetChoice(listOf(Shortcut.JAPA), hasHomeShortcuts = true)
        choices[2] = WidgetChoice(listOf(Shortcut.LOTUS))
        ShortcutsWidget().onRestored(context, intArrayOf(1, 2), intArrayOf(2, 3))
        assertEquals(WidgetChoices.DEFAULT, choices[1])
        assertEquals(WidgetChoice(listOf(Shortcut.JAPA), hasHomeShortcuts = true), choices[2])
        assertEquals(WidgetChoice(listOf(Shortcut.LOTUS)), choices[3])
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

private const val ICON_SIZE = 96
private const val MAX_DIFFERENCE = 64
