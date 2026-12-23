package com.stickerlauncher.feature.appdrawer

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

class LauncherAppRepository(
    private val packageManager: PackageManager
) {
    fun loadLaunchableApps(): List<LauncherApp> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(launcherIntent, 0)
        }

        val installTimes = mutableMapOf<String, Long>()
        return activities.mapNotNull { resolveInfo ->
            val activityInfo = resolveInfo.activityInfo ?: return@mapNotNull null
            val packageName = activityInfo.packageName ?: return@mapNotNull null
            val activityName = activityInfo.name ?: return@mapNotNull null
            LauncherApp(
                label = resolveInfo.loadLabel(packageManager)?.toString()
                    ?.takeIf(String::isNotBlank) ?: packageName,
                packageName = packageName,
                activityName = activityName,
                icon = runCatching { resolveInfo.loadIcon(packageManager) }.getOrNull(),
                firstInstallTime = installTimes.getOrPut(packageName) {
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            packageManager.getPackageInfo(
                                packageName,
                                PackageManager.PackageInfoFlags.of(0L)
                            ).firstInstallTime
                        } else {
                            @Suppress("DEPRECATION")
                            packageManager.getPackageInfo(packageName, 0).firstInstallTime
                        }
                    }.getOrDefault(0L)
                }
            )
        }.distinctBy(LauncherApp::stableId)
    }
}

fun LauncherApp.toLaunchIntent(): Intent =
    Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setClassName(packageName, activityName)
