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
    val homeStyle = prefs.homeUiStyle

    val forceLight = when (prefs.colorSurfaceMode) {
        ColorSurfaceMode.LIGHT -> true
        ColorSurfaceMode.AUTO_SYSTEM -> !systemDark
        ColorSurfaceMode.DARK, ColorSurfaceMode.OLED_BLACK -> false
        else -> preset.isLight
    }
    val forceOled = prefs.colorSurfaceMode == ColorSurfaceMode.OLED_BLACK ||
        preset == ThemePreset.OLED_PITCH_BLACK ||
        style == DesignStylePreset.CYBERPUNK_TERMINAL

    val customAccent = if (prefs.accentHex.isNotBlank() && !prefs.accentHex.equals("auto", true)) {
        LuxuryPalettes.parseHex(prefs.accentHex, Color(preset.previewAccentHex))
    } else {
        Color(preset.previewAccentHex)
    }
    val useDefaultAccent = prefs.accentHex.isBlank() || prefs.accentHex.equals("auto", true)

    val isLight = if (prefs.colorSurfaceMode == ColorSurfaceMode.DARK || forceOled) {
        false
    } else if (prefs.colorSurfaceMode == ColorSurfaceMode.LIGHT) {
        true
    } else {
        preset.isLight || (prefs.colorSurfaceMode == ColorSurfaceMode.AUTO_SYSTEM && !systemDark)
    }

    val baseBg = when {
        forceOled -> Color(0xFF000000)
        isLight && !preset.isLight -> Color(0xFFF7F6F2)
        !isLight && preset.isLight -> Color(0xFF0B0E14)
        else -> Color(preset.previewBgHex)
    }
    val baseBgBottom = when {
        forceOled -> Color(0xFF020307)
        preset == ThemePreset.OBSIDIAN_PRO && !isLight -> Color(0xFF101624)
        preset == ThemePreset.MIDNIGHT_AURORA && !isLight -> Color(0xFF10172E)
        isLight -> baseBg.copy(alpha = 1f)
        else -> Color(preset.previewSurfaceHex).copy(alpha = 0.94f)
    }
    val surface = when {
        forceOled -> Color(0xFF0B0D12)
        isLight && !preset.isLight -> Color(0xFFFFFFFF)
        !isLight && preset.isLight -> Color(0xFF141923)
        else -> Color(preset.previewSurfaceHex)
    }
    val elevated = when {
        forceOled -> Color(0xFF131722)
        isLight -> when (preset) {
            ThemePreset.SOLAR_SAND -> Color(0xFFF4EDE0)
            ThemePreset.SAGE_CREAM -> Color(0xFFE9EFE5)
            else -> Color(0xFFEEECE7)
        }
        preset == ThemePreset.NORD_FROST -> Color(0xFF3B4252)
        preset == ThemePreset.GUNMETAL_GOLD -> Color(0xFF21252F)
        preset == ThemePreset.TITANIUM_SLATE -> Color(0xFF262D3B)
        else -> Color(
            red = (surface.red + 0.045f).coerceAtMost(1f),
            green = (surface.green + 0.050f).coerceAtMost(1f),
            blue = (surface.blue + 0.065f).coerceAtMost(1f)
        )
    }

    val primary = if (useDefaultAccent) {
        if (style == DesignStylePreset.CYBERPUNK_TERMINAL) Color(0xFF22D3EE)
        else Color(preset.previewAccentHex)
    } else {
        customAccent
    }
    val secondary = if (useDefaultAccent) {
        if (style == DesignStylePreset.CYBERPUNK_TERMINAL) Color(0xFF38BDF8)
        else Color(preset.previewAccentEndHex)
    } else {
        Color(
            red = (primary.red * 0.85f + 0.15f).coerceIn(0f, 1f),
            green = (primary.green * 0.90f + 0.10f).coerceIn(0f, 1f),
            blue = (primary.blue * 0.95f + 0.05f).coerceIn(0f, 1f)
        )
    }
    val onPrimary = LuxuryPalettes.accessibleOnColor(primary)

    val effectiveRadius = when {
        homeStyle == com.example.core.config.HomeUiStyle.NEON_CYBER -> 10f
        style == DesignStylePreset.CYBERPUNK_TERMINAL -> 6f
        style == DesignStylePreset.NEOBRUTALISM -> prefs.cornerRadiusDp.coerceAtMost(10f)
        else -> prefs.cornerRadiusDp.coerceIn(8f, 28f)
    }
    val borderWidth = when {
        homeStyle == com.example.core.config.HomeUiStyle.NEON_CYBER -> 1.3f
        homeStyle == com.example.core.config.HomeUiStyle.GLASS_LUXURY -> 1.0f
        style == DesignStylePreset.MINIMAL_ZEN -> 0.5f
        style == DesignStylePreset.MATERIAL_SOFT -> 0.6f
        style == DesignStylePreset.GLASSMORPHISM -> 1.0f
        style == DesignStylePreset.CYBERPUNK_TERMINAL -> 1.3f
        style == DesignStylePreset.NEOBRUTALISM -> 2.0f
        else -> 0.8f
    }
    val hardShadowOffset = if (style == DesignStylePreset.NEOBRUTALISM) 4f else 0f

    val border = when {
        homeStyle == com.example.core.config.HomeUiStyle.NEON_CYBER -> primary.copy(alpha = 0.62f)
        homeStyle == com.example.core.config.HomeUiStyle.GLASS_LUXURY ->
            if (isLight) Color(0xFF0F172A).copy(alpha = 0.12f) else Color.White.copy(alpha = 0.14f)
        style == DesignStylePreset.MINIMAL_ZEN ->
            if (isLight) Color(0xFF0F172A).copy(alpha = 0.07f) else Color.White.copy(alpha = 0.06f)
        style == DesignStylePreset.NEOBRUTALISM -> if (isLight) Color(0xFF0B0E14) else primary
        style == DesignStylePreset.CYBERPUNK_TERMINAL -> primary.copy(alpha = 0.55f)
        else -> if (isLight) Color(0xFF0F172A).copy(alpha = 0.10f) else Color.White.copy(alpha = 0.11f)
    }

    val textPrimary = if (isLight) Color(0xFF111827) else Color(0xFFF8FAFC)
    val textSecondary = if (isLight) Color(0xFF475569) else Color(0xFF94A3B8)
    val textTertiary = if (isLight) Color(0xFF64748B) else Color(0xFF7C8CA3)

    val glassSurfaceAlpha = when {
        homeStyle == com.example.core.config.HomeUiStyle.GLASS_LUXURY -> prefs.glassOpacity.coerceIn(0.58f, 0.88f)
        style == DesignStylePreset.GLASSMORPHISM -> prefs.glassOpacity.coerceIn(0.66f, 0.94f)
        style == DesignStylePreset.MINIMAL_ZEN -> prefs.glassOpacity.coerceIn(0.88f, 1.0f)
        style == DesignStylePreset.MATERIAL_SOFT -> 0.97f
        style == DesignStylePreset.NEOBRUTALISM -> 1.0f
        style == DesignStylePreset.CYBERPUNK_TERMINAL -> 0.94f
        else -> 0.92f
    }

    val animScale = if (prefs.reducedMotion) 0f else prefs.animationSpeed.durationFactor

    val tokens = AetherTokens(
        preset = preset,
        designStyle = style,
        homeStyle = homeStyle,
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
        statusSafe = if (isLight) Color(0xFF047857) else Color(0xFF34D399),
        statusBlocked = if (isLight) Color(0xFFDC2626) else Color(0xFFF87171),
        burnEmber = Color(0xFFF97316),
        cornerRadiusDp = effectiveRadius,
        glassOpacity = prefs.glassOpacity,
        blurIntensity = prefs.blurIntensity,
        dynamicGradientEnabled = prefs.dynamicGradientEnabled,
        animationScale = animScale,
        reducedMotion = prefs.reducedMotion,
        showWallpaperBackdrop = preset == ThemePreset.MIDNIGHT_AURORA ||
            homeStyle == com.example.core.config.HomeUiStyle.GLASS_LUXURY ||
            !prefs.customWallpaperUri.isNullOrBlank()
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
        preferences.homeUiStyle,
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
        val profileBoost = if (preferences.userProfileMode.isSeniorLike) 1.20f else 1.0f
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
