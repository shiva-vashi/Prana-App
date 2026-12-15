package com.shivavashi.prana.widget

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class SlokaPickerTest {

    // --- parseKey ---

    @Test
    fun parseKey_validKey_returnsChapterAndVerse() {
        assertEquals(2 to 47, SlokaPicker.parseKey("2-47"))
    }

    @Test
    fun parseKey_firstAndLastVerses_areAccepted() {
        assertEquals(1 to 1, SlokaPicker.parseKey("1-1"))
        assertEquals(18 to 78, SlokaPicker.parseKey("18-78"))
    }

    @Test
    fun parseKey_chapterOutsideOneToEighteen_returnsNull() {
        assertNull(SlokaPicker.parseKey("0-1"))
        assertNull(SlokaPicker.parseKey("19-1"))
    }

    @Test
    fun parseKey_verseZero_returnsNull() {
        assertNull(SlokaPicker.parseKey("2-0"))
    }

    @Test
    fun parseKey_malformedKeys_returnNull() {
        listOf("", "2", "2-", "-47", "2.47", "a-b", "2-47-1", " 2-47", "2-1000").forEach { key ->
            assertNull(SlokaPicker.parseKey(key), "expected null for \"$key\"")
        }
    }

    // --- pick ---

    @Test
    fun pick_emptyList_returnsNull() {
        assertNull(SlokaPicker.pick(emptyList(), previous = null))
    }

    @Test
    fun pick_singleKeyThatWasShownLast_stillReturnsIt() {
        assertEquals("1-1", SlokaPicker.pick(listOf("1-1"), previous = "1-1"))
    }

    @Test
    fun pick_neverRepeatsThePreviousKey() {
        val keys = listOf("1-1", "2-47", "18-66")
        val random = Random(seed = 108)

        repeat(500) {
            assertNotEquals("2-47", SlokaPicker.pick(keys, previous = "2-47", random = random))
        }
    }

    @Test
    fun pick_overManyDraws_reachesEveryOtherKey() {
        val keys = listOf("1-1", "2-47", "3-21", "18-66")
        val random = Random(seed = 42)

        val seen = (1..500).mapNotNull { SlokaPicker.pick(keys, previous = "1-1", random = random) }.toSet()

        assertEquals(setOf("2-47", "3-21", "18-66"), seen)
    }

    @Test
    fun pick_previousNotInList_picksFromAllKeys() {
        val keys = listOf("1-1", "2-47")
        val random = Random(seed = 7)

        val seen = (1..200).mapNotNull { SlokaPicker.pick(keys, previous = "9-9", random = random) }.toSet()

        assertEquals(keys.toSet(), seen)
    }

    // --- Sloka ---

    @Test
    fun reference_isChapterDotVerse() {
        assertEquals("2.47", Sloka(chapter = 2, verse = 47, translation = "text").reference)
    }
}
