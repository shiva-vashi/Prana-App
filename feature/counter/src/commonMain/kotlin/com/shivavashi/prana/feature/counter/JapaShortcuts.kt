package com.shivavashi.prana.feature.counter

import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutName
import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.domain.usecase.CountsUseCases
import com.shivavashi.prana.domain.usecase.ObserveCountListUseCase
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.all_insights_title
import com.shivavashi.prana.feature.counter.generated.resources.deleted_title
import com.shivavashi.prana.feature.counter.generated.resources.list_title
import com.shivavashi.prana.feature.counter.generated.resources.shortcut_all_counts
import com.shivavashi.prana.feature.counter.generated.resources.shortcut_insights
import com.shivavashi.prana.feature.counter.generated.resources.shortcut_last_count
import com.shivavashi.prana.feature.counter.navigation.AllInsightsRoute
import com.shivavashi.prana.feature.counter.navigation.CountInsightsRoute
import com.shivavashi.prana.feature.counter.navigation.CountListRoute
import com.shivavashi.prana.feature.counter.navigation.CounterRoute
import com.shivavashi.prana.feature.counter.navigation.DeletedCountsRoute
import com.shivavashi.prana.feature.counter.navigation.GroupInsightsRoute
import com.shivavashi.prana.feature.counter.navigation.GroupRoute
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.ShortcutTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.jetbrains.compose.resources.StringResource

/**
 * The last count, the list, the insights of all japa, the deleted counts, and the user's own counts and groups with
 * their insights, for Home.
 */
class JapaShortcuts(private val overview: ObserveCountListUseCase, private val useCases: CountsUseCases) :
    ShortcutSource {

    override val title: StringResource? = Res.string.list_title
    override val order = 1

    override fun observe(): Flow<List<AppShortcut>> = combine(overview(), useCases.observeLast()) { overview, last ->
        val counts = overview.all.filterNot { it.isCompleted }
        val groups = overview.groups.map { it.group }
        buildList {
            add(lastCountShortcut(last))
            add(AppShortcut("japa", PageIcons.Japa, ShortcutName.Text(Res.string.shortcut_all_counts), CountListRoute))
            add(
                AppShortcut(
                    "japa.insights",
                    PageIcons.Insights,
                    ShortcutName.Text(Res.string.all_insights_title),
                    AllInsightsRoute,
                ),
            )
            add(
                AppShortcut(
                    "japa.deleted",
                    PageIcons.Japa,
                    ShortcutName.Text(Res.string.deleted_title),
                    DeletedCountsRoute,
                ),
            )
            counts.mapTo(this) {
                AppShortcut(
                    ShortcutTarget.COUNT.idOf(it.id),
                    PageIcons.Japa,
                    ShortcutName.Own(it.title),
                    CounterRoute(it.id),
                )
            }
            groups.mapTo(this) {
                AppShortcut(
                    ShortcutTarget.GROUP.idOf(it.id),
                    PageIcons.Group,
                    ShortcutName.Own(it.name),
                    GroupRoute(it.id),
                )
            }
            counts.mapTo(this) {
                insights(ShortcutTarget.COUNT_INSIGHTS.idOf(it.id), it.title, CountInsightsRoute(it.id))
            }
            groups.mapTo(this) {
                insights(ShortcutTarget.GROUP_INSIGHTS.idOf(it.id), it.name, GroupInsightsRoute(it.id))
            }
        }
    }

    /** Follows the count last added to. Without one it opens the list, so that it never goes away. */
    fun lastCountShortcut(last: Count?): AppShortcut {
        val name = ShortcutName.Text(Res.string.shortcut_last_count)
        return AppShortcut(
            id = "japa.last",
            icon = PageIcons.Japa,
            name = name,
            route = last?.let { CounterRoute(it.id) } ?: CountListRoute,
            isDefault = true,
            homeName = last?.let { ShortcutName.Own(it.title) } ?: name,
        )
    }

    fun insights(id: String, about: String, route: Any) =
        AppShortcut(id, PageIcons.Insights, ShortcutName.Text(Res.string.shortcut_insights, about), route)
}
