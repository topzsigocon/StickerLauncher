package com.stickerlauncher.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private data class ThemeColors(val primary: Color, val secondary: Color, val tertiary: Color, val background: Color, val surface: Color, val onSurface: Color)

private fun colorsFor(styleKey: String): ThemeColors = when (styleKey.lowercase()) {
    "scrapbook" -> ThemeColors(Color(0xFFE879A8), Color(0xFFB86AD9), Color(0xFFFFB86B), Color(0xFFFFF7F8), Color.White, Color(0xFF713B55))
    "minimal" -> ThemeColors(Color(0xFF64748B), Color(0xFF94A3B8), Color(0xFF0F766E), Color(0xFFF7F8FA), Color.White, Color(0xFF334155))
    "arcade" -> ThemeColors(Color(0xFF9B7BFF), Color(0xFF38D6C5), Color(0xFFFF6FAE), Color(0xFF17152B), Color(0xFF29234A), Color(0xFFF1EAFE))
    "celebration" -> ThemeColors(Color(0xFFE5A928), Color(0xFFE879A8), Color(0xFF65A98B), Color(0xFFFFFBEA), Color.White, Color(0xFF76541B))
    else -> ThemeColors(Color(0xFF7777C8), Color(0xFF8B8BD8), Color(0xFF16A34A), Color(0xFFF7F8FC), Color.White, Color(0xFF45456A))
}

@Composable
fun StickerLauncherTheme(styleKey: String = "sticker_cards", content: @Composable () -> Unit) {
    val colors = colorsFor(styleKey)
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = colors.primary, secondary = colors.secondary, tertiary = colors.tertiary,
            background = colors.background, surface = colors.surface, onPrimary = Color.White,
            onBackground = colors.onSurface, onSurface = colors.onSurface,
            surfaceVariant = colors.background, onSurfaceVariant = colors.onSurface
        ),
        content = content
    )
}
