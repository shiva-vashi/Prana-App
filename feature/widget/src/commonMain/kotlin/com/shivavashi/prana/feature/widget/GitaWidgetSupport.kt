package com.shivavashi.prana.feature.widget

/** Whether this platform has the home-screen widget: only then does it bind a [GitaWidgetController]. */
class GitaWidgetSupport(controller: GitaWidgetController?) {
    val isAvailable: Boolean = controller != null
}
