package com.floatspace.app

import android.content.pm.ApplicationInfo

data class LaunchableApp(
    val packageName: String,
    val label: String,
    val applicationInfo: ApplicationInfo
)

enum class LaunchResult { STARTED, NOT_INSTALLED, NO_LAUNCH_ACTIVITY, FAILED }

data class LaunchOutcome(val result: LaunchResult, val message: String)
