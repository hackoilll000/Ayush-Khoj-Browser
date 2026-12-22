package com.example.ui.theme

import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.config.BrowserFontPreset
import com.example.core.config.FontWeightMode
import java.io.File

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Light),
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold)
)

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Light),
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val InterFamily = FontFamily(
    Font(R.font.inter, FontWeight.Light),
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val OutfitFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Light),
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold)
)

val DmSansFamily = FontFamily(
    Font(R.font.dm_sans, FontWeight.Light),
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.SemiBold),
    Font(R.font.dm_sans, FontWeight.Bold)
)

val ManropeFamily = FontFamily(
    Font(R.font.manrope, FontWeight.Light),
    Font(R.font.manrope, FontWeight.Normal),
    Font(R.font.manrope, FontWeight.Medium),
    Font(R.font.manrope, FontWeight.SemiBold),
    Font(R.font.manrope, FontWeight.Bold)
)

val SoraFamily = FontFamily(
    Font(R.font.sora, FontWeight.Light),
    Font(R.font.sora, FontWeight.Normal),
    Font(R.font.sora, FontWeight.Medium),
    Font(R.font.sora, FontWeight.SemiBold),
    Font(R.font.sora, FontWeight.Bold)
)

val LexendFamily = FontFamily(
    Font(R.font.lexend, FontWeight.Light),
    Font(R.font.lexend, FontWeight.Normal),
    Font(R.font.lexend, FontWeight.Medium),
    Font(R.font.lexend, FontWeight.SemiBold),
    Font(R.font.lexend, FontWeight.Bold)
)

val LoraFamily = FontFamily(
    Font(R.font.lora, FontWeight.Light),
    Font(R.font.lora, FontWeight.Normal),
    Font(R.font.lora, FontWeight.Medium),
    Font(R.font.lora, FontWeight.SemiBold),
    Font(R.font.lora, FontWeight.Bold)
)

val FiraCodeFamily = FontFamily(
    Font(R.font.fira_code, FontWeight.Light),
    Font(R.font.fira_code, FontWeight.Normal),
    Font(R.font.fira_code, FontWeight.Medium),
    Font(R.font.fira_code, FontWeight.SemiBold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Light),
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold)
)

val PlayfairDisplayFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Light),
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.Medium),
    Font(R.font.playfair_display, FontWeight.SemiBold)
)

fun resolveFontFamily(preset: BrowserFontPreset, customFontPath: String = ""): FontFamily {
    if (customFontPath.isNotBlank()) {
        val loaded = runCatching {
            val file = File(customFontPath)
            if (file.exists() && file.canRead() && file.length() > 128L) {
                FontFamily(Typeface.createFromFile(file))
            } else {
                null
            }
        }.getOrNull()
        if (loaded != null) return loaded
    }
    return when (preset) {
        BrowserFontPreset.PLUS_JAKARTA_SANS -> PlusJakartaSansFamily
        BrowserFontPreset.SPACE_GROTESK -> SpaceGroteskFamily
        BrowserFontPreset.INTER -> InterFamily
        BrowserFontPreset.OUTFIT -> OutfitFamily
        BrowserFontPreset.DM_SANS -> DmSansFamily
        BrowserFontPreset.MANROPE -> ManropeFamily
        BrowserFontPreset.SORA -> SoraFamily
        BrowserFontPreset.LEXEND -> LexendFamily
        BrowserFontPreset.LORA -> LoraFamily
        BrowserFontPreset.PLAYFAIR_SERIF -> PlayfairDisplayFamily
        BrowserFontPreset.JETBRAINS_MONO -> JetBrainsMonoFamily
        BrowserFontPreset.FIRA_CODE -> FiraCodeFamily
        BrowserFontPreset.ACCESSIBILITY_WIDE -> LexendFamily
    }
}

fun buildAetherTypography(
    fontPreset: BrowserFontPreset,
    customFontPath: String = "",
    scaleMultiplier: Float = 1.0f,
    fontWeightMode: FontWeightMode = FontWeightMode.REGULAR,
    letterSpacingOffsetSp: Float = 0.0f
): Typography {
    val s = scaleMultiplier.coerceIn(0.85f, 1.50f)
    val isWide = fontPreset == BrowserFontPreset.ACCESSIBILITY_WIDE
    val display = resolveFontFamily(fontPreset, customFontPath)
    val body = when {
        customFontPath.isNotBlank() -> display
        fontPreset == BrowserFontPreset.JETBRAINS_MONO -> JetBrainsMonoFamily
        fontPreset == BrowserFontPreset.FIRA_CODE -> FiraCodeFamily
        fontPreset == BrowserFontPreset.DM_SANS -> DmSansFamily
        fontPreset == BrowserFontPreset.MANROPE -> ManropeFamily
        fontPreset == BrowserFontPreset.OUTFIT -> OutfitFamily
        fontPreset == BrowserFontPreset.LEXEND || isWide -> LexendFamily
        else -> InterFamily
    }
    val wideBoost = (if (isWide) 0.55f else 0f) + letterSpacingOffsetSp.coerceIn(-0.4f, 1.2f)

    val bodyWeight = when (fontWeightMode) {
        FontWeightMode.LIGHT -> FontWeight.Light
        FontWeightMode.REGULAR -> FontWeight.Normal
        FontWeightMode.MEDIUM -> FontWeight.Medium
    }
    val labelWeight = when (fontWeightMode) {
        FontWeightMode.LIGHT -> FontWeight.Normal
        FontWeightMode.REGULAR -> FontWeight.Medium
        FontWeightMode.MEDIUM -> FontWeight.SemiBold
    }
    val titleWeight = when (fontWeightMode) {
        FontWeightMode.LIGHT -> FontWeight.Medium
        FontWeightMode.REGULAR -> FontWeight.SemiBold
        FontWeightMode.MEDIUM -> FontWeight.Bold
    }

    return Typography(
        displayLarge = TextStyle(
            fontFamily = display,
            fontWeight = titleWeight,
            fontSize = (40f * s).sp,
            lineHeight = (46f * s).sp,
            letterSpacing = (-0.7f + wideBoost).sp
        ),
        displayMedium = TextStyle(
            fontFamily = display,
            fontWeight = titleWeight,
            fontSize = (28f * s).sp,
            lineHeight = (34f * s).sp,
            letterSpacing = (-0.45f + wideBoost).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = display,
            fontWeight = titleWeight,
            fontSize = (22f * s).sp,
            lineHeight = (28f * s).sp,
            letterSpacing = (-0.25f + wideBoost).sp
        ),
        titleLarge = TextStyle(
            fontFamily = display,
            fontWeight = titleWeight,
            fontSize = (18f * s).sp,
            lineHeight = (24f * s).sp,
            letterSpacing = (-0.15f + wideBoost).sp
        ),
        titleMedium = TextStyle(
            fontFamily = body,
            fontWeight = titleWeight,
            fontSize = (15f * s).sp,
            lineHeight = (21f * s).sp,
            letterSpacing = wideBoost.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = bodyWeight,
            fontSize = (15f * s).sp,
            lineHeight = (22f * s).sp,
            letterSpacing = wideBoost.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = bodyWeight,
            fontSize = (13f * s).sp,
            lineHeight = (19f * s).sp,
            letterSpacing = wideBoost.sp
        ),
        labelLarge = TextStyle(
            fontFamily = body,
            fontWeight = labelWeight,
            fontSize = (13f * s).sp,
            lineHeight = (18f * s).sp,
            letterSpacing = wideBoost.sp
        ),
        labelMedium = TextStyle(
            fontFamily = body,
            fontWeight = titleWeight,
            fontSize = (12f * s).sp,
            lineHeight = (15f * s).sp,
            letterSpacing = (0.12f + wideBoost).sp
        ),
        labelSmall = TextStyle(
            fontFamily = body,
            fontWeight = labelWeight,
            fontSize = (11f * s).sp,
            lineHeight = (14f * s).sp,
            letterSpacing = (0.12f + wideBoost).sp
        )
    )
}

val Typography = buildAetherTypography(BrowserFontPreset.INTER)
