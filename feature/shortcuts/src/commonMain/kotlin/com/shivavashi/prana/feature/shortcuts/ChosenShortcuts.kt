package com.shivavashi.prana.feature.shortcuts

import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.domain.usecase.ObserveShortcutsUseCase
import com.shivavashi.prana.model.MAX_SHORTCUTS
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.StringResource

/** The shortcuts under one heading; a null [title] is "More". */
data class ShortcutGroup(val title: StringResource?, val shortcuts: List<AppShortcut>) {
    /** The same in every language. */
    internal val key: String get() = title?.key ?: "more"
}

/** Home's shortcuts for what is outside its page, such as the widget. */
class ChosenShortcuts(private val sources: List<ShortcutSource>, private val chosen: ObserveShortcutsUseCase) {

    /** In Home's order, also while they are turned off in Settings. */
    fun observe(): Flow<List<AppShortcut>> = combine(sources.observeGroups(), chosen()) { groups, ids ->
        groups.chosen(ids)
    }

    /** What the shortcut opens now, or null when it is gone. */
    suspend fun routeOf(id: String): Any? =
        sources.observeGroups().first().flatMap { it.shortcuts }.find { it.id == id }?.route
}

/** Everything that can be chosen now, in the order of the page to choose it. */
internal fun List<ShortcutSource>.observeGroups(): Flow<List<ShortcutGroup>> {
    val sources = sortedBy { it.order }
    return combine(sources.map { it.observe() }) { offered ->
        val (titled, others) = sources.zip(offered).partition { (source, _) -> source.title != null }
        val more = ShortcutGroup(title = null, others.flatMap { (_, shortcuts) -> shortcuts })
        (titled.map { (source, shortcuts) -> ShortcutGroup(source.title, shortcuts) } + more)
            .filter { it.shortcuts.isNotEmpty() }
    }
}

/** Those with these [ids], in their order, without what is gone; the defaults before the first choice. */
internal fun List<ShortcutGroup>.chosen(ids: List<String>?): List<AppShortcut> {
    val offered = flatMap { it.shortcuts }
    val chosen = if (ids == null) {
        offered.filter { it.isDefault }
    } else {
        ids.mapNotNull { id -> offered.find { it.id == id } }
    }
    return chosen.take(MAX_SHORTCUTS)
}
