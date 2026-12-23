package com.stickerlauncher.feature.appdrawer

import org.junit.Assert.assertEquals
import org.junit.Test

class AppCatalogTest {
    private val apps = listOf(
        LauncherApp("YouTube", "com.example.youtube", "MainActivity", null, 300L),
        LauncherApp("Calendar", "com.example.calendar", "MainActivity", null, 100L),
        LauncherApp("Camera", "com.example.camera", "MainActivity", null, 200L)
    )

    @Test
    fun searchMatchesLabelsWithoutCaseSensitivity() {
        val result = AppCatalog.visibleApps(
            apps, "youT", emptySet(), false, AppSortOrder.NAME_ASCENDING
        )
        assertEquals(listOf("YouTube"), result.map(LauncherApp::label))
    }

    @Test
    fun searchAlsoMatchesPackageNames() {
        val result = AppCatalog.visibleApps(
            apps, "example.camera", emptySet(), false, AppSortOrder.NAME_ASCENDING
        )
        assertEquals(listOf("Camera"), result.map(LauncherApp::label))
    }

    @Test
    fun hiddenAppsAreExcludedFromNormalViewAndIncludedInHiddenView() {
        val hidden = setOf("com.example.camera")
        val normal = AppCatalog.visibleApps(
            apps, "", hidden, false, AppSortOrder.NAME_ASCENDING
        )
        val hiddenResult = AppCatalog.visibleApps(
            apps, "", hidden, true, AppSortOrder.NAME_ASCENDING
        )
        assertEquals(listOf("Calendar", "YouTube"), normal.map(LauncherApp::label))
        assertEquals(listOf("Camera"), hiddenResult.map(LauncherApp::label))
    }

    @Test
    fun supportsAllRequestedSortOrders() {
        assertEquals(
            listOf("Calendar", "Camera", "YouTube"),
            AppCatalog.visibleApps(apps, "", emptySet(), false, AppSortOrder.NAME_ASCENDING)
                .map(LauncherApp::label)
        )
        assertEquals(
            listOf("YouTube", "Camera", "Calendar"),
            AppCatalog.visibleApps(apps, "", emptySet(), false, AppSortOrder.NAME_DESCENDING)
                .map(LauncherApp::label)
        )
        assertEquals(
            listOf("YouTube", "Camera", "Calendar"),
            AppCatalog.visibleApps(apps, "", emptySet(), false, AppSortOrder.RECENTLY_INSTALLED)
                .map(LauncherApp::label)
        )
    }
}
