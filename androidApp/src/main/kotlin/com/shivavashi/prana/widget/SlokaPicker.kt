package com.shivavashi.prana.widget

import kotlin.random.Random

/** One verse as the widget shows it: where it sits in the Gita, its English translation and notes. */
data class Sloka(
    val chapter: Int,
    val verse: Int,
    val translation: String,
    val explanation: String = "",
    val wordMeanings: String = "",
) {
    /** "2.47": the usual way to cite a Gita verse. */
    val reference: String get() = "$chapter.$verse"
}

/**
 * Pure selection logic for the Gita widget, kept free of Android types so it
 * runs in plain JVM unit tests.
 */
object SlokaPicker {

    /** The Gita has 18 chapters. */
    private const val CHAPTER_COUNT = 18

    private val KEY = Regex("""^(\d{1,2})-(\d{1,3})$""")

    /**
     * Parses a verse key of the form "chapter-verse" (as used by the bundled
     * `gita_en.json`), returning `null` for anything else.
     */
    fun parseKey(key: String): Pair<Int, Int>? {
        val match = KEY.matchEntire(key) ?: return null
        val chapter = match.groupValues[1].toInt()
        val verse = match.groupValues[2].toInt()
        return if (chapter in 1..CHAPTER_COUNT && verse >= 1) chapter to verse else null
    }

    /**
     * Picks a random key, never [previous] when there is any other choice, so
     * the widget does not show the same verse twice in a row. Returns `null`
     * only when [keys] is empty.
     */
    fun pick(keys: List<String>, previous: String?, random: Random = Random.Default): String? {
        if (keys.isEmpty()) return null
        val candidates = keys.filter { it != previous }.ifEmpty { keys }
        return candidates[random.nextInt(candidates.size)]
    }
}
