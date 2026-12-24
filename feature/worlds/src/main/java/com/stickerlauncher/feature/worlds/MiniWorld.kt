package com.stickerlauncher.feature.worlds

enum class MiniWorldStyle(val key: String, val defaultCover: String) {
    SCRAPBOOK("scrapbook", "🌸"),
    MINIMAL("minimal", "💼"),
    ARCADE("arcade", "🎮"),
    CELEBRATION("celebration", "⭐"),
    STICKER_CARDS("sticker_cards", "✨");

    companion object {
        fun fromKey(key: String): MiniWorldStyle = entries.firstOrNull { it.key == key } ?: STICKER_CARDS
    }
}
