package com.shivavashi.prana

import android.app.Activity
import android.app.Application
import android.os.Bundle

/** Knows whether the user can see the app now. [PranaApplication] registers it before any page opens. */
class AppOnScreen : Application.ActivityLifecycleCallbacks {
    private var started = 0

    /** False too while the phone's screen is off. */
    val isOnScreen: Boolean get() = started > 0

    override fun onActivityStarted(activity: Activity) {
        started++
    }

    override fun onActivityStopped(activity: Activity) {
        started--
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
