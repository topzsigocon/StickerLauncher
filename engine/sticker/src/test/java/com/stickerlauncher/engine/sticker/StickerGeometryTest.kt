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

    @Test fun transformRejectsNonFinitePositionAndRotation() {
        assertThrows(IllegalArgumentException::class.java) {
            Transform2D(Float.NaN, 0f, 10f, 10f)
        }
        assertThrows(IllegalArgumentException::class.java) {
            Transform2D(0f, 0f, 10f, 10f, rotationDegrees = Float.POSITIVE_INFINITY)
        }
    }

    @Test fun transformRejectsOverflowingBoundsAndScaledDimensions() {
        assertThrows(IllegalArgumentException::class.java) {
            Transform2D(Float.MAX_VALUE, 0f, Float.MAX_VALUE, 10f)
        }
        assertThrows(IllegalArgumentException::class.java) {
            Transform2D(0f, 0f, Float.MAX_VALUE, 10f, scaleX = 2f)
        }
    }

    @Test fun transformRejectsNonFiniteScaleAndOpacity() {
        assertThrows(IllegalArgumentException::class.java) {
            Transform2D(0f, 0f, 10f, 10f, scaleX = Float.POSITIVE_INFINITY)
        }
        assertThrows(IllegalArgumentException::class.java) {
            Transform2D(0f, 0f, 10f, 10f, opacity = Float.NaN)
        }
    }

    @Test fun stickerStyleRejectsInvalidDimensionsAndOpacity() {
        assertThrows(IllegalArgumentException::class.java) { StickerStyle(outlineWidth = -1f) }
        assertThrows(IllegalArgumentException::class.java) { StickerStyle(shadowRadius = Float.NaN) }
        assertThrows(IllegalArgumentException::class.java) { StickerStyle(shadowOpacity = 1.1f) }
    }

    @Test fun topmostVisibleStickerWins() {
        val low = sticker().copy(id = "low", layer = LayerProperties(1))
        val high = sticker().copy(id = "high", layer = LayerProperties(5))
        assertEquals("high", listOf(low, high).topmostAt(Point2D(60f, 60f))?.id)
    }
}
