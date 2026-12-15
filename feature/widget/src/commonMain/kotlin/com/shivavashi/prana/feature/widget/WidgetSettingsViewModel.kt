package com.shivavashi.prana.feature.widget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the Gita widget page shows. */
data class WidgetSettingsState(
    val settings: GitaWidgetSettings = GitaWidgetSettings(),
    /** The verse on the widget now; null while it loads or if none could be read. */
    val verse: GitaVerse? = null,
    val isLoadingVerse: Boolean = true,
    val canAddToHomeScreen: Boolean = false,
    /** Set when the launcher refused to add the widget; the page explains how to add it by hand. */
    val addFailed: Boolean = false,
    /** Set when Add was tapped but the widget is already on the home screen; nothing was added. */
    val alreadyAdded: Boolean = false,
)

sealed interface WidgetSettingsIntent {
    data class SetTheme(val theme: WidgetTheme) : WidgetSettingsIntent
    data class SetInterval(val interval: RefreshInterval) : WidgetSettingsIntent
    data class SetShown(val field: DisplayField, val on: Boolean) : WidgetSettingsIntent
    data object NextVerse : WidgetSettingsIntent
    data object AddToHomeScreen : WidgetSettingsIntent
    data object DismissMessage : WidgetSettingsIntent
}

/** The Gita widget page: preview, add to home screen, theme, what to show, how often it changes. */
class WidgetSettingsViewModel(private val controller: GitaWidgetController) : ViewModel() {

    private data class Local(
        val verse: GitaVerse? = null,
        val isLoadingVerse: Boolean = true,
        val addFailed: Boolean = false,
        val alreadyAdded: Boolean = false,
    )

    private val local = MutableStateFlow(Local())

    val state: StateFlow<WidgetSettingsState> = combine(controller.settings, local) { settings, local ->
        WidgetSettingsState(
            settings = settings,
            verse = local.verse,
            isLoadingVerse = local.isLoadingVerse,
            canAddToHomeScreen = controller.canAddToHomeScreen(),
            addFailed = local.addFailed,
            alreadyAdded = local.alreadyAdded,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        WidgetSettingsState(settings = controller.settings.value),
    )

    init {
        viewModelScope.launch {
            val verse = controller.currentVerse()
            local.update { it.copy(verse = verse, isLoadingVerse = false) }
        }
    }

    fun onIntent(intent: WidgetSettingsIntent) {
        when (intent) {
            is WidgetSettingsIntent.SetTheme -> save { it.copy(theme = intent.theme) }
            is WidgetSettingsIntent.SetInterval -> save { it.copy(interval = intent.interval) }
            is WidgetSettingsIntent.SetShown -> save { it.with(intent.field, intent.on) }
            WidgetSettingsIntent.NextVerse -> nextVerse()
            WidgetSettingsIntent.AddToHomeScreen -> addToHomeScreen()
            WidgetSettingsIntent.DismissMessage -> local.update { it.copy(addFailed = false, alreadyAdded = false) }
        }
    }

    private fun save(change: (GitaWidgetSettings) -> GitaWidgetSettings) {
        val current = controller.settings.value
        val next = change(current)
        if (next == current) return
        viewModelScope.launch { controller.updateSettings(next) }
    }

    /** Checked on every tap, since the widget can be added or removed outside the app. */
    private fun addToHomeScreen() {
        if (controller.isOnHomeScreen()) {
            local.update { it.copy(alreadyAdded = true, addFailed = false) }
            return
        }
        val added = controller.requestAddToHomeScreen()
        local.update { it.copy(addFailed = !added, alreadyAdded = false) }
    }

    private fun nextVerse() {
        if (local.value.isLoadingVerse) return
        local.update { it.copy(isLoadingVerse = true) }
        viewModelScope.launch {
            val verse = controller.nextVerse()
            local.update { it.copy(verse = verse ?: it.verse, isLoadingVerse = false) }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
