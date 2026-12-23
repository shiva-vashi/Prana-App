package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.typedDecimal
import com.shivavashi.prana.model.typedDigits
import kotlin.test.Test
import kotlin.test.assertEquals

/** The one rule for what counts as a number in a text field. */
class TypedNumberTest {

    @Test
    fun digits_ofEveryKeyboardBecomePlainOnes() {
        listOf("108", "१०८", "১০৮", "௧௦௮", "١٠٨", "１०8").forEach { assertEquals("108", typedDigits(it, 3), it) }
    }

    @Test
    fun digits_leaveOutTheRestAndStopAtTheLimit() {
        mapOf("" to "", "abc" to "", "10,800" to "10800", "-1a2 " to "12", "1234567" to "12345", "½²" to "")
            .forEach { (typed, digits) -> assertEquals(digits, typedDigits(typed, 5), typed) }
    }

    @Test
    fun decimal_takesAPointOrACommaAndTwoDecimals() {
        mapOf(
            "" to "",
            "." to ".",
            "0,1" to "0.1",
            ".5" to ".5",
            "5." to "5.",
            "12.345" to "12.34",
            "1.2.3" to "1.2",
            "१२.५" to "12.5",
            "a7 min" to "7",
        ).forEach { (typed, number) -> assertEquals(number, typedDecimal(typed, 2), typed) }
    }

    @Test
    fun decimal_limitsTheWholePartOnly() {
        assertEquals("123", typedDecimal("1234", 3))
        assertEquals("12", typedDecimal("123.45", 2))
        assertEquals("180.25", typedDecimal("180.25", 3))
    }
}
