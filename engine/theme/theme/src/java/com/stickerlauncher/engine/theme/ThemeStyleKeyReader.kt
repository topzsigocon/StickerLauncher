package com.stickerlauncher.engine.theme

/** Reads the deliberately small, version-stable visual style key from a theme styles.json file. */
object ThemeStyleKeyReader {
    private val allowed = setOf("scrapbook", "minimal", "arcade", "celebration", "sticker_cards")

    fun read(json: String): String? {
        if (json.length > 256 * 1024) return null
        val raw = Regex("\\\"styleKey\\\"\\s*:\\s*\\\"([a-zA-Z0-9_-]{1,40})\\\"")
            .find(json)?.groupValues?.get(1)?.lowercase() ?: return null
        return raw.takeIf { it in allowed }
    }
}
