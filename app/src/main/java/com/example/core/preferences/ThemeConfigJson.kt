package com.example.core.preferences

import com.example.core.config.AnimationSpeedPreset
import com.example.core.config.BackgroundStyle
import com.example.core.config.BrowserFontPreset
import com.example.core.config.ButtonShapePreset
import com.example.core.config.ButtonStylePreset
import com.example.core.config.ColorSurfaceMode
import com.example.core.config.DesignStylePreset
import com.example.core.config.FontWeightMode
import com.example.core.config.ThemePreset
import com.example.core.config.UiDensityMode
import org.json.JSONObject

/**
 * Portable, human-readable Theme Configuration JSON schema enabling one-tap export & import
 * of the entire Ayush Khoj visual customization state without restarting the app.
 */
data class ThemeConfigJson(
    val schemaVersion: Int = 1,
    val themePresetId: String = ThemePreset.OBSIDIAN_PRO.id,
    val designStyleId: String = DesignStylePreset.GLASSMORPHISM.id,
    val colorSurfaceModeId: String = ColorSurfaceMode.DARK.id,
    val accentHex: String = "auto",
    val dynamicGradientEnabled: Boolean = true,
    val cornerRadiusDp: Float = 18f,
    val glassOpacity: Float = 0.86f,
    val blurIntensity: Float = 22f,
    val fontPresetId: String = BrowserFontPreset.INTER.id,
    val uiScale: Float = 1.0f,
    val uiDensityId: String = UiDensityMode.COMFORTABLE.id,
    val animationSpeedId: String = AnimationSpeedPreset.NORMAL_1X.id,
    val reducedMotion: Boolean = false,
    val backgroundStyleId: String = BackgroundStyle.OBSIDIAN_MESH.id,
    val wallpaperBlur: Float = 14f,
    val wallpaperDim: Float = 0.42f,
    val floatingBottomDock: Boolean = true,
    val toolbarAtTop: Boolean = false,
    val verticalTabDrawerEnabled: Boolean = false,
    val fontWeightModeId: String = FontWeightMode.REGULAR.id,
    val letterSpacingSp: Float = 0.0f,
    val buttonShapePresetId: String = ButtonShapePreset.SQUIRCLE.id,
    val buttonStylePresetId: String = ButtonStylePreset.FILLED.id,
    val buttonHeightDp: Int = 48,
    val thumbZoneAnchor: Boolean = true,
    val liquidGlassTopBar: Boolean = true,
    val floatingMediaPill: Boolean = true,
    val aiAccentLining: Boolean = true,
    val restrictedBlurOnly: Boolean = true
) {
    fun encode(): String = JSONObject().apply {
        put("schemaVersion", schemaVersion)
        put("themePreset", themePresetId)
        put("designStyle", designStyleId)
        put("colorSurfaceMode", colorSurfaceModeId)
        put("accentHex", accentHex)
        put("dynamicGradient", dynamicGradientEnabled)
        put("cornerRadiusDp", cornerRadiusDp.toDouble())
        put("glassOpacity", glassOpacity.toDouble())
        put("blurIntensity", blurIntensity.toDouble())
        put("fontPreset", fontPresetId)
        put("fontWeightMode", fontWeightModeId)
        put("letterSpacingSp", letterSpacingSp.toDouble())
        put("uiScale", uiScale.toDouble())
        put("uiDensity", uiDensityId)
        put("animationSpeed", animationSpeedId)
        put("reducedMotion", reducedMotion)
        put("backgroundStyle", backgroundStyleId)
        put("wallpaperBlur", wallpaperBlur.toDouble())
        put("wallpaperDim", wallpaperDim.toDouble())
        put("floatingBottomDock", floatingBottomDock)
        put("toolbarAtTop", toolbarAtTop)
        put("verticalTabDrawer", verticalTabDrawerEnabled)
        put("buttonShapePreset", buttonShapePresetId)
        put("buttonStylePreset", buttonStylePresetId)
        put("buttonHeightDp", buttonHeightDp)
        put("thumbZoneAnchor", thumbZoneAnchor)
        put("liquidGlassTopBar", liquidGlassTopBar)
        put("floatingMediaPill", floatingMediaPill)
        put("aiAccentLining", aiAccentLining)
        put("restrictedBlurOnly", restrictedBlurOnly)
    }.toString(2)

    companion object {
        fun fromPreferences(p: BrowserPreferences): ThemeConfigJson = ThemeConfigJson(
            themePresetId = p.themePreset.id,
            designStyleId = p.designStylePreset.id,
            colorSurfaceModeId = p.colorSurfaceMode.id,
            accentHex = p.accentHex,
            dynamicGradientEnabled = p.dynamicGradientEnabled,
            cornerRadiusDp = p.cornerRadiusDp,
            glassOpacity = p.glassOpacity,
            blurIntensity = p.blurIntensity,
            fontPresetId = p.fontPreset.id,
            uiScale = p.uiScale,
            uiDensityId = p.uiDensityMode.id,
            animationSpeedId = p.animationSpeed.id,
            reducedMotion = p.reducedMotion,
            backgroundStyleId = p.backgroundStyle.id,
            wallpaperBlur = p.wallpaperBlur,
            wallpaperDim = p.wallpaperDim,
            floatingBottomDock = p.floatingBottomDock,
            toolbarAtTop = p.toolbarAtTop,
            verticalTabDrawerEnabled = p.verticalTabDrawerEnabled,
            fontWeightModeId = p.fontWeightMode.id,
            letterSpacingSp = p.letterSpacingSp,
            buttonShapePresetId = p.buttonShapePreset.id,
            buttonStylePresetId = p.buttonStylePreset.id,
            buttonHeightDp = p.buttonHeightDp,
            thumbZoneAnchor = p.thumbZoneAnchor,
            liquidGlassTopBar = p.liquidGlassTopBar,
            floatingMediaPill = p.floatingMediaPill,
            aiAccentLining = p.aiAccentLining,
            restrictedBlurOnly = p.restrictedBlurOnly
        )

        fun decode(raw: String): Result<ThemeConfigJson> = runCatching {
            val obj = JSONObject(raw.trim())
            ThemeConfigJson(
                schemaVersion = obj.optInt("schemaVersion", 1),
                themePresetId = ThemePreset.fromId(obj.optString("themePreset")).id,
                designStyleId = DesignStylePreset.fromId(obj.optString("designStyle")).id,
                colorSurfaceModeId = ColorSurfaceMode.fromId(obj.optString("colorSurfaceMode")).id,
                accentHex = obj.optString("accentHex", "auto").ifBlank { "auto" },
                dynamicGradientEnabled = obj.optBoolean("dynamicGradient", true),
                cornerRadiusDp = obj.optDouble("cornerRadiusDp", 18.0).toFloat().coerceIn(0f, 28f),
                glassOpacity = obj.optDouble("glassOpacity", 0.86).toFloat().coerceIn(0.2f, 1.0f),
                blurIntensity = obj.optDouble("blurIntensity", 22.0).toFloat().coerceIn(0f, 40f),
                fontPresetId = BrowserFontPreset.fromId(obj.optString("fontPreset")).id,
                uiScale = obj.optDouble("uiScale", 1.0).toFloat().coerceIn(0.85f, 1.35f),
                uiDensityId = UiDensityMode.fromId(obj.optString("uiDensity")).id,
                animationSpeedId = AnimationSpeedPreset.fromId(obj.optString("animationSpeed")).id,
                reducedMotion = obj.optBoolean("reducedMotion", false),
                backgroundStyleId = BackgroundStyle.fromId(obj.optString("backgroundStyle")).id,
                wallpaperBlur = obj.optDouble("wallpaperBlur", 14.0).toFloat().coerceIn(0f, 36f),
                wallpaperDim = obj.optDouble("wallpaperDim", 0.42).toFloat().coerceIn(0f, 0.85f),
                floatingBottomDock = obj.optBoolean("floatingBottomDock", true),
                toolbarAtTop = obj.optBoolean("toolbarAtTop", false),
                verticalTabDrawerEnabled = obj.optBoolean("verticalTabDrawer", false),
                fontWeightModeId = FontWeightMode.fromId(obj.optString("fontWeightMode")).id,
                letterSpacingSp = obj.optDouble("letterSpacingSp", 0.0).toFloat().coerceIn(-0.4f, 1.2f),
                buttonShapePresetId = ButtonShapePreset.fromId(obj.optString("buttonShapePreset")).id,
                buttonStylePresetId = ButtonStylePreset.fromId(obj.optString("buttonStylePreset")).id,
                buttonHeightDp = obj.optInt("buttonHeightDp", 48).coerceIn(48, 60),
                thumbZoneAnchor = obj.optBoolean("thumbZoneAnchor", true),
                liquidGlassTopBar = obj.optBoolean("liquidGlassTopBar", true),
                floatingMediaPill = obj.optBoolean("floatingMediaPill", true),
                aiAccentLining = obj.optBoolean("aiAccentLining", true),
                restrictedBlurOnly = obj.optBoolean("restrictedBlurOnly", true)
            )
        }
    }
}
