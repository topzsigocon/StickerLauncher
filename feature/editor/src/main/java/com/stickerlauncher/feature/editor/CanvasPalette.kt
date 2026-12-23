package com.stickerlauncher.feature.editor

import androidx.compose.ui.graphics.Color

/** Theme-aware canvas and sticker presentation tokens. */
data class CanvasPalette(
    val page: Color,
    val stage: Color,
    val accent: Color,
    val label: Color,
    val stickerOutline: Color,
    val shadow: Color,
    val stickerCornerRadius: Float,
    val selectionStroke: Float
) {
    companion object {
        fun fromStyleKey(key: String): CanvasPalette = when (key.lowercase()) {
            "scrapbook" -> CanvasPalette(Color(0xFFFFF7F8), Color(0xFFFCE4EC), Color(0xFFE879A8), Color(0xFF713B55), Color.White, Color(0xFF9D5474), 26f, 3.5f)
            "minimal" -> CanvasPalette(Color(0xFFF7F8FA), Color(0xFFE9EDF2), Color(0xFF64748B), Color(0xFF334155), Color(0xFFE2E8F0), Color(0xFF475569), 12f, 2f)
            "arcade" -> CanvasPalette(Color(0xFF17152B), Color(0xFF29234A), Color(0xFFB58CFF), Color(0xFFF1EAFE), Color(0xFFE9D5FF), Color(0xFF080617), 18f, 4f)
            "celebration" -> CanvasPalette(Color(0xFFFFFBEA), Color(0xFFFFF0C2), Color(0xFFE5A928), Color(0xFF76541B), Color(0xFFFFFEF5), Color(0xFF9A6B17), 24f, 3.5f)
            else -> CanvasPalette(Color(0xFFFFF9F4), Color(0xFFE8E9FF), Color(0xFF7777C8), Color(0xFF45456A), Color.White, Color(0xFF55558A), 22f, 3f)
        }
    }
}
