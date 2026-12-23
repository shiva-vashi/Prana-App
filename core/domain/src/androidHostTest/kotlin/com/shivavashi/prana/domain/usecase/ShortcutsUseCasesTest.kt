package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.ShortcutTarget
import com.shivavashi.prana.testing.FakeShortcutsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ShortcutsUseCasesTest {

    private val shortcuts = FakeShortcutsRepository()

    @Test
    fun change_keepsEachOnce_andFiveAtMost() = runTest {
        val change = ChangeShortcutsUseCase(shortcuts)
        change { listOf("a", "b", "a", "c", "d", "e", "f") }
        assertEquals(listOf("a", "b", "c", "d", "e"), ObserveShortcutsUseCase(shortcuts)().first())
    }

    @Test
    fun aTarget_readsOnlyItsOwnIds() {
        assertEquals("count:7", ShortcutTarget.COUNT.idOf(7))
        assertEquals(7L, ShortcutTarget.COUNT.thingIn("count:7"))
        assertNull(ShortcutTarget.COUNT.thingIn("count-insights:7"))
        assertNull(ShortcutTarget.COUNT.thingIn("breathe:OM"))
    }
}
