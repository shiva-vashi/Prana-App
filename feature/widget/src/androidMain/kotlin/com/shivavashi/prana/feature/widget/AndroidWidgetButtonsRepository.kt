package com.shivavashi.prana.feature.widget

import android.content.Context
import com.shivavashi.prana.domain.repository.WidgetButtonsRepository
import com.shivavashi.prana.model.WidgetButtons

/** [WidgetButtonsRepository] over [WidgetChoices]. */
internal class AndroidWidgetButtonsRepository(private val context: Context) : WidgetButtonsRepository {
    private val choices = WidgetChoices(context)

    override fun placed(): List<WidgetButtons> = choices.saved(ShortcutsWidget.placedIds(context))

    override fun restore(saved: List<WidgetButtons>) {
        choices.restore(saved) { ShortcutsWidget.placedIds(context) }
        ShortcutsWidget.refresh(context)
    }

    override fun reset() {
        choices.reset()
        ShortcutsWidget.refresh(context)
    }
}
