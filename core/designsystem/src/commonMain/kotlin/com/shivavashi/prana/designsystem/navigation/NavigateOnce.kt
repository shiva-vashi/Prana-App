package com.shivavashi.prana.designsystem.navigation

import androidx.navigation.NavController

/** Opens [route]. A quick second tap finds it on top already and doesn't open it again. */
fun NavController.navigateOnce(route: Any) = navigate(route) { launchSingleTop = true }
