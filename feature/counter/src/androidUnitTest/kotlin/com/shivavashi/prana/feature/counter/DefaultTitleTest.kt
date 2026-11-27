package com.shivavashi.prana.feature.counter

import com.shivavashi.prana.feature.counter.ui.defaultCountTitle
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultTitleTest {
    private val now = LocalDateTime(2026, 11, 27, 9, 5)

    @Test
    fun usesIsoDateTimeWhenFree() = assertEquals("2026-11-27T09:05", defaultCountTitle(now, listOf("My Japa")))

    @Test
    fun appendsFirstFreeNumber() = assertEquals(
        "2026-11-27T09:05_2",
        defaultCountTitle(now, listOf("2026-11-27T09:05", "2026-11-27t09:05_1 ", "2026-11-27T09:05_3")),
    )
}
