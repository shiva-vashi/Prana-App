package com.shivavashi.prana.feature.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.shivavashi.prana.designsystem.theme.PranaTheme

/**
 * Chooses the buttons of one placed widget. The launcher opens it.
 * Like the widget, it follows the phone's light or dark mode.
 */
class WidgetSettingsActivity : ComponentActivity() {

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
        setContent {
            PranaTheme {
                WidgetSettingsScreen(
                    initial = choices[id],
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
