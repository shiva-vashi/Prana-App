package com.shivavashi.prana.model

/** As many as fit side by side on Home. */
const val MAX_SHORTCUTS = 5

/**
 * What a shortcut to one of the user's own things opens. Its id is the [key], a colon and the thing's own id, such
 * as "count:7". The keys are in backup files, so they can never change.
 */
enum class ShortcutTarget(private val key: String) {
    COUNT("count"),
    COUNT_INSIGHTS("count-insights"),
    GROUP("group"),
    GROUP_INSIGHTS("group-insights"),
    VOW("sankalpa"),
    ;

    fun idOf(thing: Long): String = "$key:$thing"

    /** The thing's own id if [shortcutId] is a shortcut to one of these, or null. */
    fun thingIn(shortcutId: String): Long? =
        shortcutId.takeIf { it.startsWith("$key:") }?.substringAfter(':')?.toLongOrNull()
}
