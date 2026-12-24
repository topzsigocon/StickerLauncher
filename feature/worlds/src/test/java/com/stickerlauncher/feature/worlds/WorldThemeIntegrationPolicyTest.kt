package com.stickerlauncher.feature.worlds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldThemeIntegrationPolicyTest {
    @Test fun installedThemeControlsOnlyApplicationChrome() {
        assertEquals("arcade", WorldThemeIntegrationPolicy.applicationChromeStyle(" ARCADE "))
    }

    @Test fun activeWorldControlsItsOwnCanvasStyle() {
        assertEquals("scrapbook", WorldThemeIntegrationPolicy.worldCanvasStyle("Scrapbook"))
    }

    @Test fun switchingWorldsChangesCanvasWithoutChangingInstalledTheme() {
        val installedTheme = "arcade"
        val personalWorldCanvas = WorldThemeIntegrationPolicy.worldCanvasStyle("scrapbook")
        val workWorldCanvas = WorldThemeIntegrationPolicy.worldCanvasStyle("minimal")
        assertEquals("arcade", WorldThemeIntegrationPolicy.applicationChromeStyle(installedTheme))
        assertEquals("scrapbook", personalWorldCanvas)
        assertEquals("minimal", workWorldCanvas)
        assertEquals("arcade", WorldThemeIntegrationPolicy.applicationChromeStyle(installedTheme))
    }

    @Test fun changingInstalledThemeDoesNotRewriteWorldAppearance() {
        val savedWorldStyle = "minimal"
        WorldThemeIntegrationPolicy.applicationChromeStyle("celebration")
        assertEquals("minimal", WorldThemeIntegrationPolicy.worldCanvasStyle(savedWorldStyle))
    }

    @Test fun duplicatedWorldInheritsSourceCanvasStyleNotAppTheme() {
        assertEquals("scrapbook", WorldThemeIntegrationPolicy.duplicatedWorldCanvasStyle("SCRAPBOOK"))
        assertEquals("sticker_cards", WorldThemeIntegrationPolicy.duplicatedWorldCanvasStyle("unknown"))
    }

    @Test fun validActivePageIsPreservedAcrossWorldSwitch() {
        assertEquals(1, WorldThemeIntegrationPolicy.activePageIndex("page-b", listOf("page-a", "page-b")))
    }

    @Test fun missingActivePageFallsBackToFirstAvailablePage() {
        assertEquals(0, WorldThemeIntegrationPolicy.activePageIndex("deleted-page", listOf("page-a", "page-b")))
    }

    @Test fun emptyWorldHasNoResolvableActivePage() {
        assertEquals(-1, WorldThemeIntegrationPolicy.activePageIndex("page-a", emptyList()))
        assertTrue(WorldThemeIntegrationPolicy.activePageIndex(null, emptyList()) < 0)
    }

    @Test fun invalidKeysUseStableFallback() {
        assertEquals("sticker_cards", WorldThemeIntegrationPolicy.applicationChromeStyle("missing"))
        assertEquals("sticker_cards", WorldThemeIntegrationPolicy.worldCanvasStyle(null))
    }
}
