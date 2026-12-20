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
import java.io.File

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold)
)

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val InterFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold)
)

val PlayfairDisplayFamily = FontFamily(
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
        BrowserFontPreset.PLAYFAIR_SERIF -> PlayfairDisplayFamily
        BrowserFontPreset.JETBRAINS_MONO -> JetBrainsMonoFamily
        BrowserFontPreset.ACCESSIBILITY_WIDE -> InterFamily
    }
}

fun buildAetherTypography(
    fontPreset: BrowserFontPreset,
    customFontPath: String = "",
    scaleMultiplier: Float = 1.0f
): Typography {
    val s = scaleMultiplier.coerceIn(0.85f, 1.50f)
    val isWide = fontPreset == BrowserFontPreset.ACCESSIBILITY_WIDE
    val display = resolveFontFamily(fontPreset, customFontPath)
    val body = when {
        customFontPath.isNotBlank() -> display
        fontPreset == BrowserFontPreset.JETBRAINS_MONO -> JetBrainsMonoFamily
        else -> InterFamily
    }
    val wideBoost = if (isWide) 0.65f else 0f

    return Typography(
        displayLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (40f * s).sp,
            lineHeight = (46f * s).sp,
            letterSpacing = (-0.8f + wideBoost).sp
        ),
        displayMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (28f * s).sp,
            lineHeight = (34f * s).sp,
            letterSpacing = (-0.5f + wideBoost).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (22f * s).sp,
            lineHeight = (28f * s).sp,
            letterSpacing = (-0.3f + wideBoost).sp
        ),
        titleLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18f * s).sp,
            lineHeight = (24f * s).sp,
            letterSpacing = (-0.2f + wideBoost).sp
        ),
        titleMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = (15f * s).sp,
            lineHeight = (21f * s).sp,
            letterSpacing = wideBoost.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = (15f * s).sp,
            lineHeight = (22f * s).sp,
            letterSpacing = wideBoost.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = (13f * s).sp,
            lineHeight = (19f * s).sp,
            letterSpacing = wideBoost.sp
        ),
        labelLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = (13f * s).sp,
            lineHeight = (18f * s).sp,
            letterSpacing = wideBoost.sp
        ),
        labelMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = (12f * s).sp,
            lineHeight = (15f * s).sp,
            letterSpacing = (0.15f + wideBoost).sp
        ),
        labelSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = (11f * s).sp,
            lineHeight = (14f * s).sp,
            letterSpacing = (0.15f + wideBoost).sp
        )
    )
}

val Typography = buildAetherTypography(BrowserFontPreset.INTER)
