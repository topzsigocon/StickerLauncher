package com.stickerlauncher.engine.sticker

import org.junit.Assert.*
import org.junit.Test

class StickerGeometryTest {
    private fun sticker(rotation: Float = 0f, locked: Boolean = false, visible: Boolean = true) =
        StickerDocument("cat", null, "Cat", Transform2D(10f, 20f, 100f, 80f, rotation),
            LayerProperties(1, visible, locked))

    @Test fun hitTestInsideUnrotatedBounds() {
        assertTrue(sticker().contains(Point2D(60f, 60f)))
        assertFalse(sticker().contains(Point2D(200f, 200f)))
    }

    @Test fun hitTestRespectsRotation() {
        assertTrue(sticker(90f).contains(Point2D(60f, 60f)))
        assertFalse(sticker(90f).contains(Point2D(15f, 25f)))
    }

    @Test fun lockedAndHiddenStickersCannotBeSelected() {
        assertFalse(sticker(locked = true).contains(Point2D(60f, 60f)))
        assertFalse(sticker(visible = false).contains(Point2D(60f, 60f)))
    }

    @Test fun topmostVisibleStickerWins() {
        val low = sticker().copy(id = "low", layer = LayerProperties(1))
        val high = sticker().copy(id = "high", layer = LayerProperties(5))
        assertEquals("high", listOf(low, high).topmostAt(Point2D(60f, 60f))?.id)
    }
}
