package com.stickerlauncher.engine.sticker

import kotlin.math.cos
import kotlin.math.sin

/** Persistable sticker geometry. Coordinates are workspace pixels, not screen dp. */
data class Transform2D(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val rotationDegrees: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val opacity: Float = 1f
) {
    init {
        require(width > 0f && height > 0f) { "Sticker dimensions must be positive" }
        require(scaleX > 0f && scaleY > 0f) { "Sticker scale must be positive" }
        require(opacity in 0f..1f) { "Opacity must be between 0 and 1" }
    }
}

data class LayerProperties(
    val zIndex: Long,
    val visible: Boolean = true,
    val locked: Boolean = false
)

data class StickerStyle(
    val outlineArgb: Long = 0xFFFFFFFF,
    val outlineWidth: Float = 5f,
    val shadowEnabled: Boolean = true,
    val shadowRadius: Float = 8f,
    val shadowOpacity: Float = 0.22f
)

data class StickerDocument(
    val id: String,
    val assetId: String?,
    val title: String,
    val transform: Transform2D,
    val layer: LayerProperties,
    val style: StickerStyle = StickerStyle(),
    val fallbackArgb: Long = 0xFF8B5CF6
)

data class Point2D(val x: Float, val y: Float)

/** Rotation-aware hit test. Locked/invisible layers are intentionally not selectable. */
fun StickerDocument.contains(point: Point2D): Boolean {
    if (!layer.visible || layer.locked) return false
    val cx = transform.x + transform.width / 2f
    val cy = transform.y + transform.height / 2f
    val radians = Math.toRadians((-transform.rotationDegrees).toDouble())
    val dx = point.x - cx
    val dy = point.y - cy
    val localX = (dx * cos(radians) - dy * sin(radians)).toFloat() / transform.scaleX
    val localY = (dx * sin(radians) + dy * cos(radians)).toFloat() / transform.scaleY
    return kotlin.math.abs(localX) <= transform.width / 2f &&
        kotlin.math.abs(localY) <= transform.height / 2f
}

fun List<StickerDocument>.topmostAt(point: Point2D): StickerDocument? =
    asSequence().filter { it.contains(point) }.maxByOrNull { it.layer.zIndex }
