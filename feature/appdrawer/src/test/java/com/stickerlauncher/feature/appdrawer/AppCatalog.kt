package com.stickerlauncher.feature.appdrawer

import java.util.Locale

/** Pure filtering/sorting policy, kept separate from Android PackageManager access. */
object AppCatalog {
    fun visibleApps(
        apps: List<LauncherApp>,
        query: String,
        hiddenPackages: Set<String>,
        showHidden: Boolean,
        sortOrder: AppSortOrder
    ): List<LauncherApp> {
        val normalizedQuery = query.trim().lowercase(Locale.ROOT)
        return apps.asSequence()
            .filter { app -> (app.packageName in hiddenPackages) == showHidden }
            .filter { app ->
                normalizedQuery.isEmpty() ||
                    app.label.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                    app.packageName.lowercase(Locale.ROOT).contains(normalizedQuery)
            }
            .let { sequence ->
                when (sortOrder) {
                    AppSortOrder.NAME_ASCENDING -> sequence.sortedBy { it.label.lowercase(Locale.ROOT) }
                    AppSortOrder.NAME_DESCENDING -> sequence.sortedByDescending { it.label.lowercase(Locale.ROOT) }
                    AppSortOrder.PACKAGE_NAME -> sequence.sortedBy { it.packageName.lowercase(Locale.ROOT) }
                    AppSortOrder.RECENTLY_INSTALLED -> sequence.sortedByDescending { it.firstInstallTime }
                }
            }
            .toList()
    }
}
