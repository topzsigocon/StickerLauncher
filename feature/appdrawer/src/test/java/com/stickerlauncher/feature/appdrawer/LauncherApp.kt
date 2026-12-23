package com.stickerlauncher.feature.appdrawer

import android.graphics.drawable.Drawable

/** A launchable activity discovered through the Android launcher intent contract. */
data class LauncherApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: Drawable?,
    val firstInstallTime: Long = 0L
) {
    val stableId: String get() = "$packageName/$activityName"
}

enum class AppSortOrder {
    NAME_ASCENDING,
    NAME_DESCENDING,
    PACKAGE_NAME,
    RECENTLY_INSTALLED
}
