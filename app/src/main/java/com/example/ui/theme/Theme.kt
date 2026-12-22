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
import com.example.core.config.HomeUiStyle
import com.example.core.config.ThemePreset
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

    val forceOled = prefs.colorSurfaceMode == ColorSurfaceMode.OLED_BLACK ||
        preset == ThemePreset.OLED_PITCH_BLACK ||
        style == DesignStylePreset.CYBERPUNK_TERMINAL

    val customAccent = if (prefs.accentHex.isNotBlank() && !prefs.accentHex.equals("auto", true)) {
        LuxuryPalettes.parseHex(prefs.accentHex, Color(preset.previewAccentHex))
    } else {
        Color(preset.previewAccentHex)
    }
    val useDefaultAccent = prefs.accentHex.isBlank() || prefs.accentHex.equals("auto", true)

    val isLight = when {
        prefs.colorSurfaceMode == ColorSurfaceMode.DARK || forceOled -> false
        prefs.colorSurfaceMode == ColorSurfaceMode.LIGHT -> true
        prefs.colorSurfaceMode == ColorSurfaceMode.AUTO_SYSTEM -> !systemDark
        else -> preset.isLight
    }

    val baseBg = when {
        forceOled -> Color(0xFF000000)
        isLight && !preset.isLight -> Color(0xFFF5F6F8)
        !isLight && preset.isLight -> Color(0xFF0B0E14)
        else -> Color(preset.previewBgHex)
    }
    val baseBgBottom = when {
        forceOled -> Color(0xFF030508)
        !isLight && preset == ThemePreset.OBSIDIAN_PRO -> Color(0xFF0F1624)
        !isLight && preset == ThemePreset.MIDNIGHT_AURORA -> Color(0xFF101830)
        !isLight && preset == ThemePreset.OBSIDIAN_ELECTRICAL -> Color(0xFF0D1422)
        !isLight && preset == ThemePreset.AI_STUDIO_EMERALD -> Color(0xFF0B1C18)
        !isLight && preset == ThemePreset.AI_DEV_TERMINAL -> Color(0xFF0E161E)
        !isLight && preset == ThemePreset.PORSCHE_COBALT -> Color(0xFF101829)
        !isLight && preset == ThemePreset.COBALT_TERRACOTTA -> Color(0xFF141B26)
        isLight -> baseBg.copy(alpha = 1f)
        else -> Color(preset.previewSurfaceHex).copy(alpha = 0.94f)
    }
    val surface = when {
        forceOled -> Color(0xFF0B0D12)
        isLight && !preset.isLight -> Color(0xFFFFFFFF)
        !isLight && preset.isLight -> Color(0xFF131922)
        else -> Color(preset.previewSurfaceHex)
    }
    val elevated = when {
        forceOled -> Color(0xFF131722)
        isLight -> when (preset) {
            ThemePreset.SOLAR_SAND -> Color(0xFFF2EBDD)
            ThemePreset.SAGE_CREAM -> Color(0xFFE7EDE2)
            ThemePreset.SAGE_PAPER_FOREST -> Color(0xFFE4EADD)
            ThemePreset.MINT_PALM -> Color(0xFFDFF0EA)
            ThemePreset.ALABASTER_COBALT -> Color(0xFFE8EDF6)
            else -> Color(0xFFECEAE4)
        }
        preset == ThemePreset.NORD_FROST -> Color(0xFF3B4252)
        preset == ThemePreset.GUNMETAL_GOLD -> Color(0xFF21252F)
        preset == ThemePreset.TITANIUM_SLATE -> Color(0xFF262D3B)
        preset == ThemePreset.GRAPHITE_EMERALD -> Color(0xFF222B31)
        preset == ThemePreset.CARBON_VOLT_MEDIA -> Color(0xFF1F2329)
        preset == ThemePreset.AI_STUDIO_EMERALD -> Color(0xFF162B25)
        preset == ThemePreset.PORSCHE_COBALT -> Color(0xFF1D2840)
        preset == ThemePreset.COBALT_TERRACOTTA -> Color(0xFF222B3A)
        preset == ThemePreset.OBSIDIAN_ELECTRICAL -> Color(0xFF182235)
        preset == ThemePreset.AI_DEV_TERMINAL -> Color(0xFF19232E)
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
        homeStyle == HomeUiStyle.NEON_CYBER -> 10f
        homeStyle == HomeUiStyle.EDITORIAL_MINIMAL -> 14f
        homeStyle == HomeUiStyle.LIQUID_GLASS -> prefs.cornerRadiusDp.coerceIn(18f, 28f)
        style == DesignStylePreset.CYBERPUNK_TERMINAL -> 6f
        style == DesignStylePreset.NEOBRUTALISM -> prefs.cornerRadiusDp.coerceAtMost(10f)
        style == DesignStylePreset.BOTANICAL_BENTO -> prefs.cornerRadiusDp.coerceIn(16f, 26f)
        style == DesignStylePreset.LIQUID_GLASS -> prefs.cornerRadiusDp.coerceIn(20f, 28f)
        style == DesignStylePreset.EDITORIAL_MINIMAL -> 10f
        else -> prefs.cornerRadiusDp.coerceIn(8f, 28f)
    }
    val borderWidth = when {
        homeStyle == HomeUiStyle.NEON_CYBER -> 1.2f
        homeStyle == HomeUiStyle.LIQUID_GLASS || style == DesignStylePreset.LIQUID_GLASS -> 1.0f
        homeStyle == HomeUiStyle.GLASS_LUXURY || style == DesignStylePreset.GLASSMORPHISM_2 -> 1.0f
        homeStyle == HomeUiStyle.EDITORIAL_MINIMAL || style == DesignStylePreset.EDITORIAL_MINIMAL -> 0.7f
        style == DesignStylePreset.METALLIC_EXPRESSIVE -> 1.0f
        style == DesignStylePreset.BOTANICAL_BENTO -> 0.9f
        style == DesignStylePreset.MINIMAL_ZEN -> 0.5f
        style == DesignStylePreset.MATERIAL_SOFT -> 0.6f
        style == DesignStylePreset.GLASSMORPHISM -> 0.9f
        style == DesignStylePreset.CYBERPUNK_TERMINAL -> 1.2f
        style == DesignStylePreset.NEOBRUTALISM -> 1.8f
        else -> 0.8f
    }
    val hardShadowOffset = if (style == DesignStylePreset.NEOBRUTALISM) 4f else 0f

    val border = when {
        homeStyle == HomeUiStyle.NEON_CYBER -> primary.copy(alpha = 0.55f)
        homeStyle == HomeUiStyle.LIQUID_GLASS || style == DesignStylePreset.LIQUID_GLASS ->
            if (isLight) Color(0xFF0F172A).copy(alpha = 0.13f) else Color.White.copy(alpha = 0.19f)
        style == DesignStylePreset.GLASSMORPHISM_2 ->
            if (isLight) Color(0xFF0F172A).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.22f)
        style == DesignStylePreset.METALLIC_EXPRESSIVE ->
            if (isLight) Color(0xFF334155).copy(alpha = 0.18f) else Color(0xFFCBD5E1).copy(alpha = 0.22f)
        style == DesignStylePreset.BOTANICAL_BENTO ->
            if (isLight) primary.copy(alpha = 0.20f) else Color(0xFF34D399).copy(alpha = 0.22f)
        homeStyle == HomeUiStyle.EDITORIAL_MINIMAL || style == DesignStylePreset.EDITORIAL_MINIMAL ->
            if (isLight) Color(0xFF1E293B).copy(alpha = 0.12f) else Color.White.copy(alpha = 0.12f)
        homeStyle == HomeUiStyle.GLASS_LUXURY ->
            if (isLight) Color(0xFF0F172A).copy(alpha = 0.12f) else Color.White.copy(alpha = 0.14f)
        style == DesignStylePreset.MINIMAL_ZEN ->
            if (isLight) Color(0xFF0F172A).copy(alpha = 0.07f) else Color.White.copy(alpha = 0.07f)
        style == DesignStylePreset.NEOBRUTALISM -> if (isLight) Color(0xFF0B0E14) else primary
        style == DesignStylePreset.CYBERPUNK_TERMINAL -> primary.copy(alpha = 0.52f)
        else -> if (isLight) Color(0xFF0F172A).copy(alpha = 0.10f) else Color.White.copy(alpha = 0.11f)
    }

    val specularHighlight = if (isLight) {
        Color.White.copy(alpha = 0.72f)
    } else {
        Color.White.copy(
            alpha = when (style) {
                DesignStylePreset.LIQUID_GLASS, DesignStylePreset.GLASSMORPHISM_2 -> 0.28f
                DesignStylePreset.METALLIC_EXPRESSIVE -> 0.24f
                else -> 0.14f
            }
        )
    }

    val aiLiningColor = when {
        isLight -> Color(0xFF047857)
        preset == ThemePreset.COBALT_TERRACOTTA -> Color(0xFFE07A5F)
        preset == ThemePreset.PORSCHE_COBALT -> Color(0xFF60A5FA)
        preset == ThemePreset.CARBON_VOLT_MEDIA -> Color(0xFFA3E635)
        else -> Color(0xFF10B981)
    }

    // Crisp WCAG AA+ neutral ink colors
    val textPrimary = if (isLight) Color(0xFF14181F) else Color(0xFFF3F6FA)
    val textSecondary = if (isLight) Color(0xFF435061) else Color(0xFF9FB0C4)
    val textTertiary = if (isLight) Color(0xFF5E6B7D) else Color(0xFF7B8CA3)

    val glassSurfaceAlpha = when {
        homeStyle == HomeUiStyle.LIQUID_GLASS || style == DesignStylePreset.LIQUID_GLASS ->
            prefs.glassOpacity.coerceIn(0.76f, 0.94f)
        style == DesignStylePreset.GLASSMORPHISM_2 ->
            prefs.glassOpacity.coerceIn(0.72f, 0.93f)
        homeStyle == HomeUiStyle.GLASS_LUXURY -> prefs.glassOpacity.coerceIn(0.68f, 0.90f)
        style == DesignStylePreset.GLASSMORPHISM -> prefs.glassOpacity.coerceIn(0.70f, 0.94f)
        style == DesignStylePreset.MINIMAL_ZEN -> prefs.glassOpacity.coerceIn(0.90f, 1.0f)
        style == DesignStylePreset.EDITORIAL_MINIMAL -> 0.98f
        style == DesignStylePreset.MATERIAL_SOFT -> 0.97f
        style == DesignStylePreset.METALLIC_EXPRESSIVE -> 0.95f
        style == DesignStylePreset.BOTANICAL_BENTO -> 0.94f
        style == DesignStylePreset.NEOBRUTALISM -> 1.0f
        style == DesignStylePreset.CYBERPUNK_TERMINAL -> 0.94f
        else -> 0.93f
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
        specularHighlight = specularHighlight,
        aiLiningColor = aiLiningColor,
        borderWidthDp = borderWidth,
        hardShadowOffsetDp = hardShadowOffset,
        primaryAccent = primary,
        secondaryAccent = secondary,
        onPrimaryAccent = onPrimary,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textTertiary = textTertiary,
        statusSafe = if (isLight) Color(0xFF047857) else Color(0xFF34D399),
        statusBlocked = if (isLight) Color(0xFFB91C1C) else Color(0xFFF87171),
        burnEmber = if (isLight) Color(0xFFC2410C) else Color(0xFFEA7A45),
        cornerRadiusDp = effectiveRadius,
        glassOpacity = prefs.glassOpacity,
        blurIntensity = prefs.blurIntensity,
        dynamicGradientEnabled = prefs.dynamicGradientEnabled,
        animationScale = animScale,
        reducedMotion = prefs.reducedMotion,
        showWallpaperBackdrop = preset == ThemePreset.MIDNIGHT_AURORA ||
            homeStyle == HomeUiStyle.GLASS_LUXURY ||
            homeStyle == HomeUiStyle.LIQUID_GLASS ||
            !prefs.customWallpaperUri.isNullOrBlank(),
        buttonShapePreset = prefs.buttonShapePreset,
        buttonStylePreset = prefs.buttonStylePreset,
        buttonHeightDp = prefs.buttonHeightDp.coerceIn(48, 60),
        thumbZoneAnchor = prefs.thumbZoneAnchor,
        liquidGlassTopBar = prefs.liquidGlassTopBar,
        floatingMediaPill = prefs.floatingMediaPill,
        aiAccentLining = prefs.aiAccentLining,
        restrictedBlurOnly = prefs.restrictedBlurOnly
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
        preferences.buttonShapePreset,
        preferences.buttonStylePreset,
        preferences.buttonHeightDp,
        preferences.thumbZoneAnchor,
        preferences.liquidGlassTopBar,
        preferences.floatingMediaPill,
        preferences.aiAccentLining,
        preferences.restrictedBlurOnly,
        systemDark
    ) {
        buildTokens(preferences, systemDark)
    }

    val effectiveScale = remember(preferences.uiScale, preferences.userProfileMode) {
        val profileBoost = if (preferences.userProfileMode.isSeniorLike) 1.20f else 1.0f
        (preferences.uiScale * profileBoost).coerceIn(0.85f, 1.50f)
    }

    val typography = remember(
        preferences.fontPreset,
        preferences.customFontPath,
        effectiveScale,
        preferences.fontWeightMode,
        preferences.letterSpacingSp
    ) {
        buildAetherTypography(
            fontPreset = preferences.fontPreset,
            customFontPath = preferences.customFontPath.orEmpty(),
            scaleMultiplier = effectiveScale,
            fontWeightMode = preferences.fontWeightMode,
            letterSpacingOffsetSp = preferences.letterSpacingSp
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
