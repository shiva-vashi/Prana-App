package com.shivavashi.prana.designsystem.shortcut

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * The shortcuts one feature offers for Home. A feature binds its source in its Koin module; Home and the page to
 * choose them find every bound source by themselves.
 */
interface ShortcutSource {
    /** The heading of its shortcuts on that page; null puts them under "More" at the end. */
    val title: StringResource?

    /** Lower numbers come first. */
    val order: Int

    /** What can be opened now. A chosen shortcut that isn't in it is not on Home. */
    fun observe(): Flow<List<AppShortcut>>
}

data class AppShortcut(
    /** Saved in the database and in backup files, so it can never change. Has no spaces. */
    val id: String,
    /** One of `PageIcons`: the widget saves its name and finds it there again. */
    val icon: ImageVector,
    val name: ShortcutName,
    /** The navigation route it opens. */
    val route: Any,
    /** On Home until the user chooses for the first time. */
    val isDefault: Boolean = false,
    /** Its name on Home, if that is another one. */
    val homeName: ShortcutName = name,
)

sealed interface ShortcutName {
    /** The user's own words. */
    data class Own(val text: String) : ShortcutName

    /** A text of the app, with the name it is about if it needs one. */
    data class Text(val resource: StringResource, val about: String? = null) : ShortcutName
}

@Composable
fun ShortcutName.text(): String = when (this) {
    is ShortcutName.Own -> text
    is ShortcutName.Text -> if (about == null) stringResource(resource) else stringResource(resource, about)
}

/** The same as [text], outside a page: in the app's language at this moment. */
suspend fun ShortcutName.load(): String = when (this) {
    is ShortcutName.Own -> text
    is ShortcutName.Text -> if (about == null) getString(resource) else getString(resource, about)
}
