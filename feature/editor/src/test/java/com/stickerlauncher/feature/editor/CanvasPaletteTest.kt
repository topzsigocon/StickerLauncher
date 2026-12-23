package com.stickerlauncher.feature.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class CanvasPaletteTest {
    @Test fun scrapbookUsesSoftRoundedStickerTokens() {
        val palette = CanvasPalette.fromStyleKey("scrapbook")
        assertEquals(26f, palette.stickerCornerRadius)
        assertEquals(3.5f, palette.selectionStroke)
    }

    @Test fun minimalUsesSharperGeometry() {
        val palette = CanvasPalette.fromStyleKey("minimal")
        assertEquals(12f, palette.stickerCornerRadius)
        assertEquals(2f, palette.selectionStroke)
    }

    @Test fun arcadeIsCaseInsensitiveAndHasStrongSelection() {
        val palette = CanvasPalette.fromStyleKey("ARCADE")
        assertEquals(4f, palette.selectionStroke)
    }

    @Test fun unknownStyleUsesSafeFallback() {
        assertEquals(CanvasPalette.fromStyleKey("unknown"), CanvasPalette.fromStyleKey("sticker_cards"))
    }
}
