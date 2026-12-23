package com.shivavashi.prana.designsystem.navigation

import androidx.navigation.NavController

/**
 * Goes back one page, but never pops the start page: popping it leaves the
 * NavHost empty and the app shows a blank white screen (e.g. a double tap on
 * a back arrow, or a back tap racing a "count deleted" auto-back).
 */
fun NavController.popBackStackSafely() {
    if (previousBackStackEntry != null) popBackStack()
}
