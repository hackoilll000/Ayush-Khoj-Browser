package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.core.config.ColorSurfaceMode
import com.example.core.config.DesignStylePreset
import com.example.core.config.ThemePreset
import com.example.core.config.UserProfileMode
import com.example.core.preferences.BrowserPreferences

val LocalAetherTokens = staticCompositionLocalOf<AetherTokens> {
    error("LocalAetherTokens not provided. Wrap UI in AyushKhojTheme.")
}

val LocalBrowserPreferences = staticCompositionLocalOf { BrowserPreferences() }

private fun buildTokens(
    prefs: BrowserPreferences,
    systemDark: Boolean
): Pair<AetherTokens, ColorScheme> {
    val preset = prefs.themePreset
    val style = prefs.designStylePreset

    val forceLight = when (prefs.colorSurfaceMode) {
        ColorSurfaceMode.LIGHT -> true
        ColorSurfaceMode.AUTO_SYSTEM -> !systemDark
        ColorSurfaceMode.DARK, ColorSurfaceMode.OLED_BLACK -> false
        else -> !systemDark
    }
    val forceOled = prefs.colorSurfaceMode == ColorSurfaceMode.OLED_BLACK ||
        style == DesignStylePreset.CYBERPUNK_TERMINAL

    val customAccent = if (prefs.accentHex.isNotBlank() && !prefs.accentHex.equals("auto", true)) {
        LuxuryPalettes.parseHex(prefs.accentHex, Color(preset.previewAccentHex))
    } else {
        Color(preset.previewAccentHex)
    }
    val useDefaultAccent = prefs.accentHex.isBlank() || prefs.accentHex.equals("auto", true)

    fun resolveOnAccent(c: Color) = if (c.luminance() > 0.50f) Color(0xFF0B0E14) else Color(0xFFFFFFFF)

    val isLight = if (prefs.colorSurfaceMode == ColorSurfaceMode.DARK || forceOled) {
        false
    } else {
        forceLight || preset.isLight
    }

    val baseBg = when {
        forceOled -> Color(0xFF000000)
        isLight && !preset.isLight -> Color(0xFFF6F8FC)
        !isLight && preset.isLight -> Color(0xFF0B0E14)
        else -> Color(preset.previewBgHex)
    }
    val baseBgBottom = when {
        forceOled -> Color(0xFF030508)
        preset == ThemePreset.OBSIDIAN_SLATE && !isLight -> Color(0xFF111622)
        isLight -> baseBg.copy(alpha = 1f)
        else -> Color(preset.previewSurfaceHex).copy(alpha = 0.92f)
    }
    val surface = when {
        forceOled -> Color(0xFF0C0F14)
        isLight && !preset.isLight -> Color(0xFFFFFFFF)
        !isLight && preset.isLight -> Color(0xFF171E2C)
        else -> Color(preset.previewSurfaceHex)
    }
    val elevated = when {
        forceOled -> Color(0xFF151922)
        isLight -> Color(0xFFEEF2F7)
        preset == ThemePreset.OBSIDIAN_SLATE -> Color(0xFF1E2636)
        else -> surface.copy(alpha = 1f)
    }

    val primary = if (useDefaultAccent) {
        if (style == DesignStylePreset.CYBERPUNK_TERMINAL) Color(0xFF38BDF8)
        else Color(preset.previewAccentHex)
    } else {
        customAccent
    }
    val secondary = if (useDefaultAccent) {
        if (style == DesignStylePreset.CYBERPUNK_TERMINAL) Color(0xFF22D3EE)
        else Color(preset.previewAccentEndHex)
    } else {
        Color(
            red = (primary.red * 0.85f + 0.15f).coerceIn(0f, 1f),
            green = (primary.green * 0.90f + 0.10f).coerceIn(0f, 1f),
            blue = (primary.blue * 0.95f + 0.05f).coerceIn(0f, 1f)
        )
    }
    val onPrimary = resolveOnAccent(primary)

    val effectiveRadius = when (style) {
        DesignStylePreset.CYBERPUNK_TERMINAL -> 0f
        DesignStylePreset.NEOBRUTALISM -> prefs.cornerRadiusDp.coerceAtMost(10f)
        else -> prefs.cornerRadiusDp.coerceIn(0f, 28f)
    }
    val borderWidth = when (style) {
        DesignStylePreset.MINIMAL_ZEN -> 0f
        DesignStylePreset.MATERIAL_SOFT -> 0.5f
        DesignStylePreset.GLASSMORPHISM -> 1.0f
        DesignStylePreset.CYBERPUNK_TERMINAL -> 1.2f
        DesignStylePreset.NEOBRUTALISM -> 2.2f
    }
    val hardShadowOffset = if (style == DesignStylePreset.NEOBRUTALISM) 4f else 0f

    val border = when (style) {
        DesignStylePreset.MINIMAL_ZEN -> Color.Transparent
        DesignStylePreset.NEOBRUTALISM -> if (isLight) Color(0xFF0B0E14) else primary
        DesignStylePreset.CYBERPUNK_TERMINAL -> primary.copy(alpha = 0.55f)
        else -> if (isLight) Color(0xFF0F172A).copy(alpha = 0.09f) else Color.White.copy(alpha = 0.08f)
    }

    val textPrimary = if (isLight) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val textSecondary = if (isLight) Color(0xFF475569) else Color(0xFF94A3B8)
    val textTertiary = if (isLight) Color(0xFF64748B) else Color(0xFF64748B)

    val glassSurfaceAlpha = when (style) {
        DesignStylePreset.GLASSMORPHISM -> prefs.glassOpacity.coerceIn(0.60f, 0.94f)
        DesignStylePreset.MINIMAL_ZEN -> prefs.glassOpacity.coerceIn(0.85f, 1.0f)
        DesignStylePreset.MATERIAL_SOFT -> 0.96f
        DesignStylePreset.NEOBRUTALISM -> 1.0f
        DesignStylePreset.CYBERPUNK_TERMINAL -> 0.92f
    }

    val animScale = if (prefs.reducedMotion) 0f else prefs.animationSpeed.durationFactor

    val tokens = AetherTokens(
        preset = preset,
        designStyle = style,
        densityMode = prefs.uiDensityMode,
        isLight = isLight,
        background = baseBg,
        backgroundBottom = baseBgBottom,
        surface = surface,
        elevatedSurface = elevated,
        glassSurface = surface.copy(alpha = glassSurfaceAlpha),
        hairlineBorder = border,
        borderWidthDp = borderWidth,
        hardShadowOffsetDp = hardShadowOffset,
        primaryAccent = primary,
        secondaryAccent = secondary,
        onPrimaryAccent = onPrimary,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textTertiary = textTertiary,
        statusSafe = if (isLight) Color(0xFF059669) else Color(0xFF34D399),
        statusBlocked = if (isLight) Color(0xFFDC2626) else Color(0xFFF87171),
        burnEmber = Color(0xFFF97316),
        cornerRadiusDp = effectiveRadius,
        glassOpacity = prefs.glassOpacity,
        blurIntensity = prefs.blurIntensity,
        dynamicGradientEnabled = prefs.dynamicGradientEnabled,
        animationScale = animScale,
        reducedMotion = prefs.reducedMotion,
        showWallpaperBackdrop = preset == ThemePreset.MIDNIGHT_AURORA || !prefs.customWallpaperUri.isNullOrBlank()
    )

    val scheme = if (isLight) {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            secondary = secondary,
            background = baseBg,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = elevated,
            onSurfaceVariant = textSecondary,
            outline = border
        )
    } else {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            secondary = secondary,
            background = baseBg,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = elevated,
            onSurfaceVariant = textSecondary,
            outline = border
        )
    }
    return tokens to scheme
}

@Composable
fun AyushKhojTheme(
    preferences: BrowserPreferences = BrowserPreferences(),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val (tokens, colorScheme) = remember(
        preferences.themePreset,
        preferences.designStylePreset,
        preferences.colorSurfaceMode,
        preferences.accentHex,
        preferences.dynamicGradientEnabled,
        preferences.cornerRadiusDp,
        preferences.glassOpacity,
        preferences.blurIntensity,
        preferences.uiDensityMode,
        preferences.animationSpeed,
        preferences.reducedMotion,
        preferences.customWallpaperUri,
        systemDark
    ) {
        buildTokens(preferences, systemDark)
    }

    val effectiveScale = remember(preferences.uiScale, preferences.userProfileMode) {
        val profileBoost = if (preferences.userProfileMode == UserProfileMode.SENIOR) 1.18f else 1.0f
        (preferences.uiScale * profileBoost).coerceIn(0.85f, 1.50f)
    }

    val typography = remember(preferences.fontPreset, preferences.customFontPath, effectiveScale) {
        buildAetherTypography(
            fontPreset = preferences.fontPreset,
            customFontPath = preferences.customFontPath.orEmpty(),
            scaleMultiplier = effectiveScale
        )
    }
    val shapes = remember(tokens.cornerRadiusDp) { buildAetherShapes(tokens.cornerRadiusDp) }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = tokens.isLight
            controller.isAppearanceLightNavigationBars = tokens.isLight
        }
    }

    CompositionLocalProvider(
        LocalAetherTokens provides tokens,
        LocalBrowserPreferences provides preferences
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
    AyushKhojTheme(content = content)
}
