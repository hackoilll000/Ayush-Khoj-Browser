package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.core.config.DesignStylePreset
import com.example.core.config.ThemePreset
import com.example.core.config.UiDensityMode

/**
 * Curated luxury accent palettes designed for Ayush Khoj's theme engine.
 */
data class AccentSwatch(val name: String, val hex: String, val color: Color)

object LuxuryPalettes {
    val accentSwatches: List<AccentSwatch> = listOf(
        AccentSwatch("Ice Blue", "#A5C8FF", Color(0xFFA5C8FF)),
        AccentSwatch("Electric Cyan", "#7DD3FC", Color(0xFF7DD3FC)),
        AccentSwatch("Cobalt", "#3B82F6", Color(0xFF3B82F6)),
        AccentSwatch("Aurora Indigo", "#6366F1", Color(0xFF6366F1)),
        AccentSwatch("Emerald", "#10B981", Color(0xFF10B981)),
        AccentSwatch("Neon Amber", "#F59E0B", Color(0xFFF59E0B)),
        AccentSwatch("Frost Teal", "#2DD4BF", Color(0xFF2DD4BF)),
        AccentSwatch("Rose Pulse", "#FB7185", Color(0xFFFB7185))
    )

    fun parseHex(hex: String, fallback: Color = Color(0xFFA5C8FF)): Color =
        runCatching {
            val clean = hex.trim().removePrefix("#")
            val parsed = when (clean.length) {
                6 -> "FF$clean".toLong(16)
                8 -> clean.toLong(16)
                else -> return fallback
            }
            Color(parsed)
        }.getOrDefault(fallback)

    fun toHex(color: Color): String {
        val r = (color.red * 255).toInt().coerceIn(0, 255)
        val g = (color.green * 255).toInt().coerceIn(0, 255)
        val b = (color.blue * 255).toInt().coerceIn(0, 255)
        return "#%02X%02X%02X".format(r, g, b)
    }
}

/**
 * Centralized semantic design tokens exposed via [LocalAetherTokens].
 * Every card, pill, omnibox, dock, and shortcut reacts live to changes without restarting.
 */
data class AetherTokens(
    val preset: ThemePreset,
    val designStyle: DesignStylePreset,
    val densityMode: UiDensityMode,
    val isLight: Boolean,
    val background: Color,
    val backgroundBottom: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val glassSurface: Color,
    val hairlineBorder: Color,
    val borderWidthDp: Float,
    val hardShadowOffsetDp: Float,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val onPrimaryAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val statusSafe: Color,
    val statusBlocked: Color,
    val burnEmber: Color,
    val cornerRadiusDp: Float,
    val glassOpacity: Float,
    val blurIntensity: Float,
    val dynamicGradientEnabled: Boolean,
    val animationScale: Float,
    val reducedMotion: Boolean,
    val showWallpaperBackdrop: Boolean
)
