package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.model.WidgetButtons

/** The buttons of the widgets on the phone's home screen, for backups. Not every platform has widgets. */
interface WidgetButtonsRepository {
    /** Those of each placed widget, always in the same order. */
    fun placed(): List<WidgetButtons>

    /**
     * Gives [saved], in order, to the placed widgets. What is left over waits for the widgets that the user adds next,
     * in place of what an earlier restore left. Placed widgets beyond [saved] keep their buttons.
     */
    fun restore(saved: List<WidgetButtons>)

    /** Gives every placed widget the buttons of a new one, and forgets what an earlier restore left. */
    fun reset()
}
