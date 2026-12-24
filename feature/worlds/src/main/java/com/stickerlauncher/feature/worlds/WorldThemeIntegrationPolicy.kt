package com.stickerlauncher.feature.worlds

/**
 * Keeps installed application themes separate from per-world canvas appearance.
 * Installed themes may style app chrome; a Mini World's persisted style owns its canvas.
 */
object WorldThemeIntegrationPolicy {
    fun applicationChromeStyle(installedThemeStyleKey: String?): String =
        normalize(installedThemeStyleKey)

    fun worldCanvasStyle(worldVisualStyleKey: String?): String =
        normalize(worldVisualStyleKey)

    /** Selects the persisted page when valid, otherwise the first available page. */
    fun activePageIndex(requestedPageId: String?, availablePageIds: List<String>): Int {
        if (availablePageIds.isEmpty()) return -1
        return availablePageIds.indexOf(requestedPageId).takeIf { it >= 0 } ?: 0
    }

    /** A duplicated world inherits its source canvas style, never the installed app theme. */
    fun duplicatedWorldCanvasStyle(sourceWorldStyleKey: String?): String =
        worldCanvasStyle(sourceWorldStyleKey)

    private fun normalize(key: String?): String {
        val value = key?.trim()?.lowercase().orEmpty()
        return MiniWorldStyle.entries.firstOrNull { it.key == value }?.key
            ?: MiniWorldStyle.STICKER_CARDS.key
    }
}
