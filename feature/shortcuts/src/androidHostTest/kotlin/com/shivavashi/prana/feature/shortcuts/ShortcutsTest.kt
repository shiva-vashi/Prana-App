package com.shivavashi.prana.feature.shortcuts

import android.app.Application
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.StateRestorationTester
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.OrderListTags
import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutName
import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.domain.usecase.ChangeShortcutsUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.ObserveShortcutsUseCase
import com.shivavashi.prana.feature.shortcuts.generated.resources.Res
import com.shivavashi.prana.feature.shortcuts.generated.resources.shortcuts_title
import com.shivavashi.prana.testing.FakeSettingsRepository
import com.shivavashi.prana.testing.FakeShortcutsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.jetbrains.compose.resources.StringResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class TestSource(override val order: Int, override val title: StringResource?, vararg shortcuts: AppShortcut) :
    ShortcutSource {
    val offered = MutableStateFlow(shortcuts.toList())
    override fun observe() = offered
}

private fun shortcut(id: String, isDefault: Boolean = false) =
    AppShortcut(id, PageIcons.Japa, ShortcutName.Own("Name $id"), route = id, isDefault = isDefault)

@OptIn(ExperimentalCoroutinesApi::class)
class ShortcutsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val saved = FakeShortcutsRepository()
    private val settings = FakeSettingsRepository()
    private val app = TestSource(order = 9, title = null, shortcut("backup", isDefault = true), shortcut("about"))
    private val counts = TestSource(order = 1, title = Res.string.shortcuts_title, shortcut("a", true), shortcut("b"))

    @BeforeTest
    fun setMain() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private fun CoroutineScope.viewModel() = ShortcutsViewModel(
        listOf(app, counts),
        ObserveShortcutsUseCase(saved),
        ObserveCounterSettingsUseCase(settings),
        ChangeShortcutsUseCase(saved),
    ).also { it.state.launchIn(this) }

    private val ShortcutsViewModel.ids get() = state.value.chosen.map { it.id }

    @Test
    fun groupsComeInOrder_withMoreLast_andTheDefaultsAreChosen() = runTest(dispatcher) {
        val viewModel = backgroundScope.viewModel()
        val groups = viewModel.state.value.groups
        assertEquals(listOf(Res.string.shortcuts_title, null), groups.map { it.title })
        assertEquals(listOf("a", "b", "backup", "about"), groups.flatMap { it.shortcuts }.map { it.id })
        assertEquals(listOf("a", "backup"), viewModel.ids)
    }

    @Test
    fun choosingAddsAtTheEnd_andTheUserCanWantNone() = runTest(dispatcher) {
        val viewModel = backgroundScope.viewModel()
        viewModel.onIntent(ShortcutsIntent.Choose("b", isChosen = true))
        assertEquals(listOf("a", "backup", "b"), viewModel.ids)
        listOf("a", "backup", "b").forEach { viewModel.onIntent(ShortcutsIntent.Choose(it, isChosen = false)) }
        assertEquals(emptyList(), viewModel.ids)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun moving_stopsAtTheEnds() = runTest(dispatcher) {
        saved.chosen.value = listOf("a", "b", "backup")
        val viewModel = backgroundScope.viewModel()
        viewModel.onIntent(ShortcutsIntent.Move("backup", to = 1))
        assertEquals(listOf("a", "backup", "b"), viewModel.ids)
        viewModel.onIntent(ShortcutsIntent.Move("a", to = -1))
        viewModel.onIntent(ShortcutsIntent.Move("b", to = 3))
        assertEquals(listOf("a", "backup", "b"), viewModel.ids)
        viewModel.onIntent(ShortcutsIntent.Move("a", to = 2))
        assertEquals(listOf("backup", "b", "a"), viewModel.ids)
    }

    @Test
    fun whatIsGone_isNotShown_andGivesUpItsPlaceAtTheNextChange() = runTest(dispatcher) {
        saved.chosen.value = listOf("a", "b")
        val viewModel = backgroundScope.viewModel()
        counts.offered.value = listOf(shortcut("b"))
        assertEquals(listOf("b"), viewModel.ids)
        assertEquals(listOf("a", "b"), saved.chosen.value)
        viewModel.onIntent(ShortcutsIntent.Choose("about", isChosen = true))
        assertEquals(listOf("b", "about"), saved.chosen.value)
    }

    @Test
    fun turnedOff_theyLeaveHomeButStayChosen() = runTest(dispatcher) {
        val viewModel = backgroundScope.viewModel()
        assertTrue(viewModel.state.value.isOnHome)
        settings.update { it.copy(showShortcuts = false) }
        assertFalse(viewModel.state.value.isOnHome)
        assertEquals(listOf("a", "backup"), viewModel.ids)
    }

    @Test
    fun outsideHome_theyAreTheSame_andOneThatIsGoneOpensNothing() = runTest(dispatcher) {
        val chosen = ChosenShortcuts(listOf(app, counts), ObserveShortcutsUseCase(saved))
        assertEquals(listOf("a", "backup"), chosen.observe().first().map { it.id })
        saved.chosen.value = listOf("b", "a")
        assertEquals(listOf("b", "a"), chosen.observe().first().map { it.id })
        assertEquals("b", chosen.routeOf("b"))
        counts.offered.value = listOf(shortcut("a"))
        assertEquals(listOf("a"), chosen.observe().first().map { it.id })
        assertNull(chosen.routeOf("b"))
    }

    @Test
    fun aFailedChange_isTold() = runTest(dispatcher) {
        saved.failWrites = true
        val viewModel = backgroundScope.viewModel()
        viewModel.onIntent(ShortcutsIntent.Choose("b", isChosen = true))
        assertTrue(viewModel.state.value.hasError)
        viewModel.onIntent(ShortcutsIntent.DismissError)
        assertFalse(viewModel.state.value.hasError)
    }
}

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ShortcutsScreensTest {

    private val sent = mutableListOf<Any>()
    private val all = ('a'..'f').map { shortcut(it.toString()) }

    private fun state(chosen: List<AppShortcut>) =
        ShortcutsState(listOf(ShortcutGroup(title = null, all)), chosen, isLoading = false)

    private val more = ShortcutsTags.GROUP_PREFIX + "more"

    private fun ComposeUiTest.tapGroup() {
        onNodeWithTag(ShortcutsTags.LIST).performScrollToNode(hasTestTag(more))
        onNodeWithTag(more).performClick()
    }

    @Test
    fun theRow_opensAShortcut() = runComposeUiTest {
        setContent { ShortcutRow(all.take(2), onOpen = { sent += it.id }, onEdit = { sent += "edit" }) }
        onNodeWithText("Name b", substring = true).assertExists()
        onNodeWithTag(ShortcutsTags.HOME_PREFIX + "b").performClick()
        assertEquals<List<Any>>(listOf("b"), sent)
    }

    @Test
    fun touchingAndHoldingAShortcut_opensTheEditPageOnly() = runComposeUiTest {
        setContent { ShortcutRow(all.take(2), onOpen = { sent += it.id }, onEdit = { sent += "edit" }) }
        onNodeWithTag(ShortcutsTags.HOME_PREFIX + "b").performTouchInput { longClick() }
        assertEquals<List<Any>>(listOf("edit"), sent)
    }

    @Test
    fun withFiveChosen_onlyThoseCanBeChanged() = runComposeUiTest {
        setContent { EditShortcutsScreen(state(all.take(5)), sent::add) {} }
        onNodeWithText("On Home · 5 of 5").assertExists()
        onNodeWithText("Remove one to add another.").assertExists()
        onNodeWithTag(OrderListTags.ROW_PREFIX + "b").assertIsOn().performClick()
        tapGroup()
        fun scrollTo(id: String) =
            onNodeWithTag(ShortcutsTags.LIST).performScrollToNode(hasTestTag(ShortcutsTags.CHOICE_PREFIX + id))
        scrollTo("a")
        onNodeWithTag(ShortcutsTags.CHOICE_PREFIX + "a").assertIsOn().performClick()
        scrollTo("f")
        onNodeWithTag(ShortcutsTags.CHOICE_PREFIX + "f").assertIsNotEnabled()
        assertEquals<List<Any>>(
            listOf(ShortcutsIntent.Choose("b", isChosen = false), ShortcutsIntent.Choose("a", isChosen = false)),
            sent,
        )
    }

    @Test
    fun withNoneChosen_thePageSaysSo() = runComposeUiTest {
        setContent { EditShortcutsScreen(state(emptyList()), sent::add) {} }
        onNodeWithText("None chosen yet.").assertExists()
        onNodeWithText("On Home · 0 of 5").assertExists()
        onNodeWithText("Remove one to add another.").assertDoesNotExist()
        onNodeWithTag(more).assertTextEquals("More · none chosen")
        tapGroup()
        onNodeWithTag(ShortcutsTags.CHOICE_PREFIX + "a").performClick()
        assertEquals<List<Any>>(listOf(ShortcutsIntent.Choose("a", isChosen = true)), sent)
    }

    @Test
    fun aGroup_startsClosed_andItsHeadingOpensAndClosesIt() = runComposeUiTest {
        setContent { EditShortcutsScreen(state(all.take(2)), sent::add) {} }
        fun says(state: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state)
        onNodeWithTag(more)
            .assertTextEquals("More · 2 chosen")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(says("Collapsed"))
            .assertHeightIsAtLeast(48.dp)
        onNodeWithTag(ShortcutsTags.CHOICE_PREFIX + "a").assertDoesNotExist()

        tapGroup()
        onNodeWithTag(more).assert(says("Expanded"))
        onNodeWithTag(ShortcutsTags.CHOICE_PREFIX + "a").assertExists()

        tapGroup()
        onNodeWithTag(more).assert(says("Collapsed"))
        onNodeWithTag(ShortcutsTags.CHOICE_PREFIX + "a").assertDoesNotExist()
    }

    @Test
    fun openingAGroup_leavesTheOthersClosed_andEachCountsItsOwn() = runComposeUiTest {
        val groups = listOf(ShortcutGroup(Res.string.shortcuts_title, all.take(3)), ShortcutGroup(null, all.drop(3)))
        setContent { EditShortcutsScreen(ShortcutsState(groups, all.take(2), isLoading = false), sent::add) {} }
        onNodeWithTag(more).assertTextEquals("More · none chosen")
        onNodeWithTag(ShortcutsTags.GROUP_PREFIX + "shortcuts_title")
            .assertTextEquals("Shortcuts · 2 chosen")
            .performClick()
        onNodeWithTag(ShortcutsTags.CHOICE_PREFIX + "c").assertExists()
        onNodeWithTag(ShortcutsTags.CHOICE_PREFIX + "d").assertDoesNotExist()
    }

    @Test
    fun anOpenGroup_staysOpenWhenThePhoneMakesThePageAnew() = runComposeUiTest {
        val phone = StateRestorationTester(this)
        phone.setContent { EditShortcutsScreen(state(emptyList()), sent::add) {} }
        tapGroup()
        phone.emulateSaveAndRestore()
        onNodeWithTag(ShortcutsTags.CHOICE_PREFIX + "a").assertExists()
    }
}
