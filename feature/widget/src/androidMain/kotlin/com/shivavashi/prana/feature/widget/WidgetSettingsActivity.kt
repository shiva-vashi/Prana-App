package com.shivavashi.prana.feature.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.shivavashi.prana.designsystem.theme.PranaTheme
import kotlinx.coroutines.flow.map
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/**
 * Chooses the buttons of one placed widget. The launcher opens it.
 * Like the widget, it follows the phone's light or dark mode.
 */
class WidgetSettingsActivity :
    ComponentActivity(),
    KoinComponent {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        // Until the user saves.
        setResult(Activity.RESULT_CANCELED, result)
        if (!isPlaced(id)) {
            finish()
            return
        }
        val choices = WidgetChoices(this)
        // Not from WidgetHomeShortcuts, which is empty until a widget shows them.
        val home = get<HomeShortcutsSource>().observe().map { shortcuts -> shortcuts.map { it.id }.toSet() }
        setContent {
            val homeIds by home.collectAsState(emptySet())
            PranaTheme {
                WidgetSettingsScreen(
                    initial = choices[id],
                    homeIds = homeIds,
                    onSave = {
                        choices[id] = it
                        ShortcutsWidget.refresh(this)
                        setResult(Activity.RESULT_OK, result)
                        finish()
                    },
                    onCancel = ::finish,
                )
            }
        }
    }

    private fun isPlaced(id: Int): Boolean {
        val manager = getSystemService(AppWidgetManager::class.java) ?: return false
        return id in manager.getAppWidgetIds(ComponentName(this, ShortcutsWidget::class.java))
    }
}
