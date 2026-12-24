package com.shivavashi.prana.model

import kotlinx.datetime.LocalDate

/** The parts of a group that travel in a share link. Counts are never included. */
data class SharedGroup(val name: String, val description: String?, val target: Int, val targetDate: LocalDate?)

/**
 * Group share links. The web link opens a small page that hands off to the app
 * (prana://group?...); the app also accepts the prana:// link itself, and both can
 * be pasted into the New group dialog.
 */
object GroupShare {
    const val SCHEME = "prana"
    const val HOST = "group"
    const val WEB_PAGE = "https://shiva-vashi.github.io/Prana-App/g.html"

    fun appLink(group: SharedGroup): String = "$SCHEME://$HOST?${query(group)}"

    fun webLink(group: SharedGroup): String = "$WEB_PAGE?${query(group)}"

    /**
     * Finds a group link anywhere in [text] (e.g. a whole shared message) and reads it. Anyone can write
     * a link, so what the New group dialog wouldn't take is cut, left out or refused.
     */
    @Suppress("ReturnCount") // one early return per required field
    fun parse(text: String): SharedGroup? {
        val link = LINK.find(text)?.value ?: return null
        val params = link.substringAfter('?', "").split('&')
            .mapNotNull { pair ->
                val key = pair.substringBefore('=', "")
                if (key.isEmpty()) null else key to decode(pair.substringAfter('='))
            }
            .toMap()
        val name = params["n"]?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val target = params["t"]?.withoutPunctuation()?.toIntOrNull()?.takeIf { it in 1..MAX_GROUP_TARGET }
            ?: return null
        val date = params["d"]?.withoutPunctuation()?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?.takeIf { it.isGroupTargetDate }
        return SharedGroup(
            name = name.take(MAX_GROUP_NAME),
            description = params["s"]?.trim()?.takeIf { it.isNotEmpty() }?.take(MAX_GROUP_DESCRIPTION),
            target = target,
            targetDate = date,
        )
    }

    /** A link at the end of a sentence or in brackets takes what follows it along, such as "108." or "108)". */
    private fun String.withoutPunctuation(): String = trimEnd { !it.isLetterOrDigit() }

    private fun query(group: SharedGroup): String = buildList {
        add("n=${encode(group.name)}")
        add("t=${group.target}")
        group.targetDate?.let { add("d=$it") }
        group.description?.takeIf { it.isNotBlank() }?.let { add("s=${encode(it)}") }
    }.joinToString("&")

    private val LINK = Regex("""(prana://group|https://shiva-vashi\.github\.io/Prana-App/g(\.html)?)\?\S+""")
    private const val UNRESERVED = "-_.~"
    private const val HEX = "0123456789ABCDEF"

    internal fun encode(value: String): String = buildString {
        value.encodeToByteArray().forEach { byte ->
            val c = (byte.toInt() and BYTE_MASK).toChar()
            if (byte >= 0 && (c.isLetterOrDigit() || c in UNRESERVED)) {
                append(c)
            } else {
                val b = byte.toInt() and BYTE_MASK
                append('%').append(HEX[b shr NIBBLE]).append(HEX[b and NIBBLE_MASK])
            }
        }
    }

    internal fun decode(value: String): String {
        val bytes = ArrayList<Byte>(value.length)
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '%' && i + 2 < value.length) {
                val hex = value.substring(i + 1, i + ESCAPE_LENGTH).toIntOrNull(HEX_RADIX)
                if (hex != null) {
                    bytes.add(hex.toByte())
                    i += ESCAPE_LENGTH
                    continue
                }
            }
            (if (c == '+') " " else c.toString()).encodeToByteArray().forEach { bytes.add(it) }
            i++
        }
        return bytes.toByteArray().decodeToString()
    }

    private const val BYTE_MASK = 0xFF
    private const val NIBBLE = 4
    private const val NIBBLE_MASK = 0xF
    private const val HEX_RADIX = 16

    /** A `%` and its two hex digits. */
    private const val ESCAPE_LENGTH = 3
}
