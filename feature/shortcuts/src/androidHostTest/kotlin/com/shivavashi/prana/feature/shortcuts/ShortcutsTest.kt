package com.shivavashi.prana.feature.shortcuts

import android.app.Application
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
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
    AppShortcut(id, "*", ShortcutName.Own("Name $id"), route = id, isDefault = isDefault)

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
        viewModel.onIntent(ShortcutsIntent.Move("backup", isEarlier = true))
        assertEquals(listOf("a", "backup", "b"), viewModel.ids)
        viewModel.onIntent(ShortcutsIntent.Move("a", isEarlier = true))
        viewModel.onIntent(ShortcutsIntent.Move("b", isEarlier = false))
        assertEquals(listOf("a", "backup", "b"), viewModel.ids)
        viewModel.onIntent(ShortcutsIntent.Move("a", isEarlier = false))
        assertEquals(listOf("backup", "a", "b"), viewModel.ids)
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
        onNodeWithTag(ShortcutsTags.EARLIER_PREFIX + "a").assertIsNotEnabled()
        onNodeWithTag(ShortcutsTags.LATER_PREFIX + "a").performClick()
        fun scrollTo(id: String) =
            onNodeWithTag(ShortcutsTags.LIST).performScrollToNode(hasTestTag(ShortcutsTags.CHOICE_PREFIX + id))
        scrollTo("a")
        onNodeWithTag(ShortcutsTags.CHOICE_PREFIX + "a").assertIsOn().performClick()
        scrollTo("f")
        onNodeWithTag(ShortcutsTags.CHOICE_PREFIX + "f").assertIsNotEnabled()
        assertEquals<List<Any>>(
            listOf(ShortcutsIntent.Move("a", isEarlier = false), ShortcutsIntent.Choose("a", isChosen = false)),
            sent,
        )
    }

    @Test
    fun withNoneChosen_thePageSaysSo() = runComposeUiTest {
        setContent { EditShortcutsScreen(state(emptyList()), sent::add) {} }
        onNodeWithText("None chosen yet.").assertExists()
        onNodeWithTag(ShortcutsTags.CHOICE_PREFIX + "a").performClick()
        assertEquals<List<Any>>(listOf(ShortcutsIntent.Choose("a", isChosen = true)), sent)
    }
}
