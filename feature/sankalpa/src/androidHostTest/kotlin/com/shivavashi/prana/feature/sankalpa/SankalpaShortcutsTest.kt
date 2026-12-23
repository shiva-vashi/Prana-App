package com.shivavashi.prana.feature.sankalpa

import com.shivavashi.prana.domain.usecase.ObserveVowsUseCase
import com.shivavashi.prana.feature.sankalpa.navigation.SankalpaRoute
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.testing.FakeVowsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class SankalpaShortcutsTest {

    @Test
    fun onlyActiveVows_areOffered() = runTest {
        val vow = Vow(3, "Morning", "", listOf("Lamp"), lengthDays = 21, startDay = LocalDate(2026, 12, 1), false)
        val vows = FakeVowsRepository()
        vows.vows.value = listOf(vow, vow.copy(id = 2, status = VowStatus.ENDED))
        val offered = SankalpaShortcuts(ObserveVowsUseCase(vows)).observe().first()
        assertEquals(listOf("sankalpa:3", "sankalpa", "sankalpa.new"), offered.map { it.id })
        assertEquals(SankalpaRoute(3), offered.first().route)
    }
}
