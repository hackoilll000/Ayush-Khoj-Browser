package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.core.config.ButtonShapePreset
import com.example.core.config.ButtonStylePreset
import com.example.core.config.DesignStylePreset
import com.example.core.config.HomeUiStyle
import com.example.core.config.ThemePreset
import com.example.core.config.UiDensityMode

/**
 * Curated luxury accent palettes designed for Ayush Khoj's theme engine.
 */
data class AccentSwatch(val name: String, val hex: String, val color: Color)

object LuxuryPalettes {
    val accentSwatches: List<AccentSwatch> = listOf(
        AccentSwatch("Ice Blue", "#A5C8FF", Color(0xFFA5C8FF)),
        AccentSwatch("Electric Cyan", "#38BDF8", Color(0xFF38BDF8)),
        AccentSwatch("Porsche Cobalt", "#3B82F6", Color(0xFF3B82F6)),
        AccentSwatch("Aurora Indigo", "#818CF8", Color(0xFF818CF8)),
        AccentSwatch("Emerald AI", "#10B981", Color(0xFF10B981)),
        AccentSwatch("Mint Palm", "#14B8A6", Color(0xFF14B8A6)),
        AccentSwatch("Forest Sage", "#2D6A4F", Color(0xFF2D6A4F)),
        AccentSwatch("Soft Volt", "#A3E635", Color(0xFFA3E635)),
        AccentSwatch("Terracotta", "#E07A5F", Color(0xFFE07A5F)),
        AccentSwatch("Warm Amber", "#EAB308", Color(0xFFEAB308)),
        AccentSwatch("Frost Teal", "#2DD4BF", Color(0xFF2DD4BF)),
        AccentSwatch("Rose Pulse", "#E11D48", Color(0xFFE11D48))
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

    /**
     * Exact WCAG 2.1 contrast ratio between two opaque colors (1.0f..21.0f).
     */
    fun contrastRatio(foreground: Color, background: Color): Float {
        val l1 = foreground.luminance()
        val l2 = background.luminance()
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    /**
     * Selects dark obsidian ink (#0B0E14) or crisp white (#FFFFFF) to guarantee strict
     * WCAG AA+ legibility over any accent, gradient, or surface color.
     */
    fun accessibleOnColor(background: Color): Color {
        val darkCharcoal = Color(0xFF0B0E14)
        val crispWhite = Color(0xFFFFFFFF)
        return if (contrastRatio(darkCharcoal, background) >= contrastRatio(crispWhite, background)) {
            darkCharcoal
        } else {
            crispWhite
        }
    }
}

/**
 * Centralized semantic design tokens exposed via [LocalAetherTokens].
 * Every card, pill, omnibox, dock, and shortcut reacts live to changes without restarting.
 */
data class AetherTokens(
    val preset: ThemePreset,
    val designStyle: DesignStylePreset,
    val homeStyle: HomeUiStyle,
    val densityMode: UiDensityMode,
    val isLight: Boolean,
    val background: Color,
    val backgroundBottom: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val glassSurface: Color,
    val hairlineBorder: Color,
    val specularHighlight: Color,
    val aiLiningColor: Color,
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
    val showWallpaperBackdrop: Boolean,
    val buttonShapePreset: ButtonShapePreset = ButtonShapePreset.SQUIRCLE,
    val buttonStylePreset: ButtonStylePreset = ButtonStylePreset.FILLED,
    val buttonHeightDp: Int = 48,
    val thumbZoneAnchor: Boolean = true,
    val liquidGlassTopBar: Boolean = true,
    val floatingMediaPill: Boolean = true,
    val aiAccentLining: Boolean = true,
    val restrictedBlurOnly: Boolean = true
) {
    fun animDurationMs(baseMs: Int): Int {
        if (reducedMotion || animationScale <= 0f) return 0
        return (baseMs * animationScale).toInt().coerceIn(40, 600)
    }
}
