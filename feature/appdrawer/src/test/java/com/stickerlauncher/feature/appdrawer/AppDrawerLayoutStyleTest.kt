package com.stickerlauncher.feature.appdrawer

import org.junit.Assert.assertEquals
import org.junit.Test

class AppDrawerLayoutStyleTest {
    @Test
    fun unknownStoredStyleFallsBackToStickerCards() {
        assertEquals(AppDrawerLayoutStyle.STICKER_CARDS, AppDrawerLayoutStyle.fromStoredValue("unknown"))
    }

    @Test
    fun allSupportedPersonalitiesAreAvailable() {
        assertEquals(
            listOf("STICKER_CARDS", "CLEAN_GRID", "COMPACT_COLLECTION"),
            AppDrawerLayoutStyle.entries.map { it.name }
        )
    }
}
