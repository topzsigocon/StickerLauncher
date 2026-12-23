package com.stickerlauncher.feature.worlds

import org.junit.Assert.assertEquals
import org.junit.Test

class MiniWorldStyleTest {
    @Test fun everyStyleHasStableUniqueKey() {
        val keys = MiniWorldStyle.entries.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test fun unknownStyleFallsBackToStickerCards() {
        assertEquals(MiniWorldStyle.STICKER_CARDS, MiniWorldStyle.fromKey("future-style"))
    }

    @Test fun persistedKeysResolveToTheirStyle() {
        MiniWorldStyle.entries.forEach { assertEquals(it, MiniWorldStyle.fromKey(it.key)) }
    }
}
