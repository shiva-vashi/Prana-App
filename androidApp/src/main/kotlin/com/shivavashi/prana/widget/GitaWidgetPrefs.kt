package com.shivavashi.prana.widget

import android.content.Context
import androidx.core.content.edit
import com.shivavashi.prana.feature.widget.GitaWidgetSettings

/**
 * The widget's saved settings, in the same SharedPreferences file as the verse
 * it is showing. The provider reads them on every redraw; the app's Gita widget
 * page writes them.
 */
class GitaWidgetPrefs(context: Context) {

    private val prefs = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun load(): GitaWidgetSettings {
        val defaults = GitaWidgetSettings()
        return GitaWidgetSettings(
            theme = enumOrDefault(prefs.getString(KEY_THEME, null), defaults.theme),
            showReference = prefs.getBoolean(KEY_SHOW_REFERENCE, defaults.showReference),
            showTranslation = prefs.getBoolean(KEY_SHOW_TRANSLATION, defaults.showTranslation),
            showExplanation = prefs.getBoolean(KEY_SHOW_EXPLANATION, defaults.showExplanation),
            showWordMeanings = prefs.getBoolean(KEY_SHOW_WORD_MEANINGS, defaults.showWordMeanings),
            interval = enumOrDefault(prefs.getString(KEY_INTERVAL, null), defaults.interval),
        ).let { if (it.showsAnyText) it else it.copy(showTranslation = true) }
    }

    fun save(settings: GitaWidgetSettings) {
        prefs.edit {
            putString(KEY_THEME, settings.theme.name)
            putBoolean(KEY_SHOW_REFERENCE, settings.showReference)
            putBoolean(KEY_SHOW_TRANSLATION, settings.showTranslation)
            putBoolean(KEY_SHOW_EXPLANATION, settings.showExplanation)
            putBoolean(KEY_SHOW_WORD_MEANINGS, settings.showWordMeanings)
            putString(KEY_INTERVAL, settings.interval.name)
        }
    }

    companion object {
        /** The widget's SharedPreferences file (verse state and settings). */
        const val NAME = "gita_widget"
        private const val KEY_THEME = "theme"
        private const val KEY_SHOW_REFERENCE = "show_reference"
        private const val KEY_SHOW_TRANSLATION = "show_translation"
        private const val KEY_SHOW_EXPLANATION = "show_explanation"
        private const val KEY_SHOW_WORD_MEANINGS = "show_word_meanings"
        private const val KEY_INTERVAL = "interval"

        private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
            enumValues<T>().firstOrNull { it.name == name } ?: default
    }
}
