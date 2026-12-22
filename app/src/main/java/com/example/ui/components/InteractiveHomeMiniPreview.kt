package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.config.BrowserConfig
import com.example.core.config.HomeUiStyle
import com.example.core.config.ThemePreset
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAetherTokens
import com.example.ui.theme.LuxuryPalettes

/**
 * Interactive real-time mini browser preview card shared by "Pick Your Style" Onboarding
 * and the Customization Studio. Dynamically updates background tint, search bar layout,
 * shortcut grid/bento cards, and toolbar style as soon as any preset or palette is tapped.
 */
@Composable
fun InteractiveHomeMiniPreview(
    homeStyle: HomeUiStyle,
    themePreset: ThemePreset,
    modifier: Modifier = Modifier,
    accentOverride: Color? = null,
    secondaryAccentOverride: Color? = null,
    adsBlockedCount: Long = 128L
) {
    val tokens = LocalAetherTokens.current
    val bgTop by animateColorAsState(
        targetValue = Color(themePreset.previewBgHex),
        animationSpec = tween(if (tokens.reducedMotion) 0 else 260),
        label = "preview_bg"
    )
    val cardSurface by animateColorAsState(
        targetValue = Color(themePreset.previewSurfaceHex),
        animationSpec = tween(if (tokens.reducedMotion) 0 else 260),
        label = "preview_surface"
    )
    val primary by animateColorAsState(
        targetValue = accentOverride ?: Color(themePreset.previewAccentHex),
        animationSpec = tween(if (tokens.reducedMotion) 0 else 240),
        label = "preview_accent"
    )
    val secondary by animateColorAsState(
        targetValue = secondaryAccentOverride ?: Color(themePreset.previewAccentEndHex),
        animationSpec = tween(if (tokens.reducedMotion) 0 else 240),
        label = "preview_accent_end"
    )

    val effectiveLight = if (accentOverride != null) tokens.isLight else themePreset.isLight
    val textMain = if (effectiveLight) Color(0xFF14181F) else Color(0xFFF3F6FA)
    val textSub = if (effectiveLight) Color(0xFF435061) else Color(0xFF9FB0C4)
    val onAccent = LuxuryPalettes.accessibleOnColor(primary)
    val outerCorner = when (homeStyle) {
        HomeUiStyle.NEON_CYBER -> 12.dp
        HomeUiStyle.EDITORIAL_MINIMAL -> 14.dp
        HomeUiStyle.LIQUID_GLASS -> 24.dp
        else -> 22.dp
    }
    val innerBorderColor = when (homeStyle) {
        HomeUiStyle.NEON_CYBER -> primary.copy(alpha = 0.60f)
        HomeUiStyle.LIQUID_GLASS -> if (effectiveLight) Color(0xFF0F172A).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.22f)
        HomeUiStyle.GLASS_LUXURY -> if (effectiveLight) Color(0xFF0F172A).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.18f)
        HomeUiStyle.EDITORIAL_MINIMAL -> if (effectiveLight) Color(0xFF1E293B).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.14f)
        else -> if (effectiveLight) Color(0xFF0F172A).copy(alpha = 0.10f) else Color.White.copy(alpha = 0.11f)
    }

    val previewShadow = if (effectiveLight) 8.dp else 12.dp
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = previewShadow,
                shape = RoundedCornerShape(outerCorner),
                ambientColor = primary.copy(alpha = 0.25f),
                spotColor = primary.copy(alpha = 0.25f)
            )
            .testTag("live_theme_mini_preview"),
        shape = RoundedCornerShape(outerCorner),
        color = bgTop,
        border = BorderStroke(
            width = if (homeStyle == HomeUiStyle.NEON_CYBER) 1.3.dp else 1.dp,
            color = innerBorderColor
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    if (homeStyle == HomeUiStyle.GLASS_LUXURY || homeStyle == HomeUiStyle.LIQUID_GLASS || themePreset == ThemePreset.MIDNIGHT_AURORA) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primary.copy(alpha = if (homeStyle == HomeUiStyle.LIQUID_GLASS) 0.20f else 0.26f), Color.Transparent),
                                center = Offset(size.width * 0.22f, size.height * 0.24f),
                                radius = size.maxDimension * 0.55f
                            ),
                            radius = size.maxDimension * 0.55f,
                            center = Offset(size.width * 0.22f, size.height * 0.24f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(secondary.copy(alpha = 0.18f), Color.Transparent),
                                center = Offset(size.width * 0.82f, size.height * 0.78f),
                                radius = size.maxDimension * 0.50f
                            ),
                            radius = size.maxDimension * 0.50f,
                            center = Offset(size.width * 0.82f, size.height * 0.78f)
                        )
                    } else if (homeStyle == HomeUiStyle.NEON_CYBER || tokens.aiAccentLining) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, (if (homeStyle == HomeUiStyle.NEON_CYBER) primary else tokens.aiLiningColor).copy(alpha = 0.45f), Color.Transparent)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 3f
                        )
                    }
                }
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(primary)
                        )
                        Text(
                            text = "${homeStyle.label} · ${themePreset.label}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = if (homeStyle == HomeUiStyle.NEON_CYBER) JetBrainsMonoFamily else FontFamily.Default,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = textSub,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = primary.copy(alpha = 0.16f),
                        border = BorderStroke(0.6.dp, primary.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = if (homeStyle == HomeUiStyle.NEON_CYBER) JetBrainsMonoFamily else FontFamily.Default
                            ),
                            color = if (effectiveLight) primary else textMain,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                // Style-specific mini browser preview body
                when (homeStyle) {
                    HomeUiStyle.CLEAN_DISCOVERY -> {
                        MiniWordmark(text = BrowserConfig.APP_DISPLAY_NAME, textMain = textMain, accent = primary)
                        MiniSearchBar(
                            surface = cardSurface,
                            borderColor = innerBorderColor,
                            accent = primary,
                            secondary = secondary,
                            onAccent = onAccent,
                            textSub = textSub,
                            corner = 20.dp,
                            placeholder = "Search or type URL"
                        )
                        MiniShortcutStrip(cardSurface, innerBorderColor, primary, textSub, count = 4, squareCorner = 12.dp)
                        MiniBottomToolbar(cardSurface, innerBorderColor, primary, onAccent, textSub, slim = false)
                    }

                    HomeUiStyle.GLASS_LUXURY -> {
                        MiniWordmark(text = BrowserConfig.APP_DISPLAY_NAME, textMain = textMain, accent = primary)
                        MiniSearchBar(
                            surface = cardSurface.copy(alpha = 0.72f),
                            borderColor = if (effectiveLight) Color(0xFF0F172A).copy(alpha = 0.15f) else Color.White.copy(alpha = 0.22f),
                            accent = primary,
                            secondary = secondary,
                            onAccent = onAccent,
                            textSub = textSub,
                            corner = 18.dp,
                            placeholder = "Frosted glass search…"
                        )
                        MiniShortcutStrip(
                            cardSurface.copy(alpha = 0.72f),
                            if (effectiveLight) Color(0xFF0F172A).copy(alpha = 0.12f) else Color.White.copy(alpha = 0.20f),
                            primary,
                            textSub,
                            count = 4,
                            squareCorner = 14.dp
                        )
                        MiniBottomToolbar(cardSurface.copy(alpha = 0.74f), innerBorderColor, primary, onAccent, textSub, slim = false)
                    }

                    HomeUiStyle.LIQUID_GLASS -> {
                        // Floating Liquid Glass top bar overlay preview
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(999.dp),
                            color = cardSurface.copy(alpha = 0.84f),
                            border = BorderStroke(0.9.dp, if (effectiveLight) Color(0xFF0F172A).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.24f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("ayushkhoj.app · Liquid bar", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = textMain)
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(tokens.aiLiningColor))
                            }
                        }
                        MiniSearchBar(
                            surface = cardSurface.copy(alpha = 0.82f),
                            borderColor = if (effectiveLight) Color(0xFF0F172A).copy(alpha = 0.15f) else Color.White.copy(alpha = 0.24f),
                            accent = primary,
                            secondary = secondary,
                            onAccent = onAccent,
                            textSub = textSub,
                            corner = 24.dp,
                            placeholder = "Floating glass · high contrast"
                        )
                        MiniShortcutStrip(cardSurface.copy(alpha = 0.80f), innerBorderColor, primary, textSub, count = 4, squareCorner = 16.dp)
                        MiniBottomToolbar(cardSurface.copy(alpha = 0.84f), innerBorderColor, primary, onAccent, textSub, slim = false)
                    }

                    HomeUiStyle.EDITORIAL_MINIMAL -> {
                        Spacer(modifier = Modifier.height(4.dp))
                        MiniWordmark(text = "Ayush Khoj", textMain = textMain, accent = primary, centeredOnly = true)
                        Box(modifier = Modifier.fillMaxWidth().height(0.7.dp).background(innerBorderColor))
                        MiniSearchBar(
                            surface = cardSurface,
                            borderColor = innerBorderColor,
                            accent = primary,
                            secondary = primary,
                            onAccent = onAccent,
                            textSub = textSub,
                            corner = 10.dp,
                            placeholder = "Calm editorial search…"
                        )
                        MiniShortcutStrip(cardSurface, innerBorderColor, primary, textSub, count = 4, squareCorner = 8.dp)
                        MiniBottomToolbar(cardSurface, innerBorderColor, primary, onAccent, textSub, slim = true)
                    }

                    HomeUiStyle.MINIMAL_ZEN -> {
                        Spacer(modifier = Modifier.height(6.dp))
                        MiniWordmark(text = "Focus", textMain = textMain, accent = primary, centeredOnly = true)
                        MiniSearchBar(
                            surface = cardSurface,
                            borderColor = innerBorderColor,
                            accent = primary,
                            secondary = primary,
                            onAccent = onAccent,
                            textSub = textSub,
                            corner = 999.dp,
                            placeholder = "Quiet search…"
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        MiniBottomToolbar(cardSurface, innerBorderColor, primary, onAccent, textSub, slim = true)
                    }

                    HomeUiStyle.NEON_CYBER -> {
                        MiniSearchBar(
                            surface = cardSurface,
                            borderColor = primary.copy(alpha = 0.75f),
                            accent = primary,
                            secondary = secondary,
                            onAccent = onAccent,
                            textSub = textSub,
                            corner = 8.dp,
                            placeholder = ">_ query // telemetry active",
                            mono = true
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniTelemetryChip(
                                title = "SHIELD",
                                value = "$adsBlockedCount BLK",
                                surface = cardSurface,
                                border = primary.copy(alpha = 0.55f),
                                accent = primary,
                                textMain = textMain,
                                modifier = Modifier.weight(1f)
                            )
                            MiniTelemetryChip(
                                title = "TLS",
                                value = "DOH 1.1",
                                surface = cardSurface,
                                border = primary.copy(alpha = 0.55f),
                                accent = secondary,
                                textMain = textMain,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        MiniBottomToolbar(cardSurface, primary.copy(alpha = 0.6f), primary, onAccent, textSub, slim = false, sharp = true)
                    }

                    HomeUiStyle.BENTO_GRID -> {
                        MiniSearchBar(
                            surface = cardSurface,
                            borderColor = innerBorderColor,
                            accent = primary,
                            secondary = secondary,
                            onAccent = onAccent,
                            textSub = textSub,
                            corner = 14.dp,
                            placeholder = "Search web & workspace…"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1.2f).height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = cardSurface,
                                border = BorderStroke(0.8.dp, innerBorderColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(primary.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Shield, null, tint = primary, modifier = Modifier.size(15.dp))
                                    }
                                    Column {
                                        Text("$adsBlockedCount blocked", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = textMain, maxLines = 1)
                                        Text("Trackers stopped", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = textSub, maxLines = 1)
                                    }
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(0.8f).height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = cardSurface,
                                border = BorderStroke(0.8.dp, innerBorderColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.BookmarkBorder, null, tint = primary, modifier = Modifier.size(15.dp))
                                    Text("Quick\nMarks", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, lineHeight = 12.sp), color = textMain)
                                }
                            }
                        }
                        MiniBottomToolbar(cardSurface, innerBorderColor, primary, onAccent, textSub, slim = false)
                    }

                    HomeUiStyle.CLASSIC_COMPACT -> {
                        MiniShortcutStrip(cardSurface, innerBorderColor, primary, textSub, count = 5, squareCorner = 12.dp)
                        MiniSearchBar(
                            surface = cardSurface,
                            borderColor = primary.copy(alpha = 0.55f),
                            accent = primary,
                            secondary = secondary,
                            onAccent = onAccent,
                            textSub = textSub,
                            corner = 18.dp,
                            placeholder = "Bottom omnibox · One-handed"
                        )
                        MiniBottomToolbar(cardSurface, innerBorderColor, primary, onAccent, textSub, slim = false, showTabsStrip = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniWordmark(text: String, textMain: Color, accent: Color, centeredOnly: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!centeredOnly) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, accent, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = textMain
        )
    }
}

@Composable
private fun MiniSearchBar(
    surface: Color,
    borderColor: Color,
    accent: Color,
    secondary: Color,
    onAccent: Color,
    textSub: Color,
    corner: androidx.compose.ui.unit.Dp,
    placeholder: String,
    mono: Boolean = false
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(36.dp),
        shape = RoundedCornerShape(corner),
        color = surface,
        border = BorderStroke(0.9.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = if (mono) JetBrainsMonoFamily else FontFamily.Default
                ),
                color = textSub,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(if (corner < 12.dp) RoundedCornerShape(6.dp) else CircleShape)
                    .background(Brush.linearGradient(listOf(accent, secondary))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Search, null, tint = onAccent, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
private fun MiniShortcutStrip(
    surface: Color,
    border: Color,
    accent: Color,
    textSub: Color,
    count: Int,
    squareCorner: androidx.compose.ui.unit.Dp
) {
    val labels = listOf("Wiki", "GitHub", "Search", "Docs", "Maps")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(count) { idx ->
            Surface(
                modifier = Modifier.weight(1f).height(34.dp),
                shape = RoundedCornerShape(squareCorner),
                color = surface,
                border = BorderStroke(0.7.dp, border)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = labels.getOrElse(idx) { "App" }.take(2).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = if (idx == 0) accent else textSub
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniTelemetryChip(
    title: String,
    value: String,
    surface: Color,
    border: Color,
    accent: Color,
    textMain: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = surface,
        border = BorderStroke(0.9.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFamily = JetBrainsMonoFamily), color = accent)
            Text(value, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFamily), color = textMain)
        }
    }
}

@Composable
private fun MiniBottomToolbar(
    surface: Color,
    border: Color,
    accent: Color,
    onAccent: Color,
    textSub: Color,
    slim: Boolean,
    sharp: Boolean = false,
    showTabsStrip: Boolean = false
) {
    val barShape = if (sharp) RoundedCornerShape(10.dp) else RoundedCornerShape(999.dp)
    Surface(
        modifier = Modifier.fillMaxWidth().height(if (slim) 24.dp else 30.dp),
        shape = barShape,
        color = surface,
        border = BorderStroke(0.7.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("‹", color = textSub, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            if (showTabsStrip) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Tab, null, tint = accent, modifier = Modifier.size(12.dp))
                    Text("3 Tabs", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold), color = accent)
                }
            } else {
                Icon(Icons.Outlined.Bolt, null, tint = textSub, modifier = Modifier.size(13.dp))
            }
            Box(
                modifier = Modifier.size(18.dp).clip(CircleShape).background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Search, null, tint = onAccent, modifier = Modifier.size(11.dp))
            }
            Text("3", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = textSub)
            Text("•••", color = textSub, fontSize = 10.sp)
        }
    }
}

/**
 * Elevated Style Preset selector card with 1dp inner translucent border,
 * spring scale-up animation, glowing accent border, and animated checkmark badge.
 */
@Composable
fun HomeStylePresetCard(
    style: HomeUiStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "style_card_${style.id}"
) {
    val tokens = LocalAetherTokens.current
    val haptics = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (selected && !tokens.reducedMotion) 1.025f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "style_card_scale"
    )
    val cardColor by animateColorAsState(
        targetValue = if (selected) tokens.elevatedSurface else tokens.surface,
        animationSpec = tween(if (tokens.reducedMotion) 0 else 200),
        label = "style_card_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) tokens.primaryAccent else if (tokens.isLight) Color(0xFF0F172A).copy(alpha = 0.10f) else Color.White.copy(alpha = 0.12f),
        animationSpec = tween(if (tokens.reducedMotion) 0 else 200),
        label = "style_card_border"
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = if (selected) 8.dp else 2.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = if (selected) tokens.primaryAccent.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.25f),
                spotColor = if (selected) tokens.primaryAccent.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.25f)
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable {
                if (!tokens.reducedMotion) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = cardColor,
        border = BorderStroke(if (selected) 1.8.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = style.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                AnimatedVisibility(
                    visible = selected,
                    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = tokens.primaryAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = style.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Elevated 16dp–20dp rounded Color Palette card for a balanced 2x5 grid:
 * features dual-tone gradient swatch, WCAG AA label legibility on the palette's actual surface,
 * 1dp translucent inner border, drop shadow, glowing accent border & animated checkmark badge.
 */
@Composable
fun ThemePaletteCard(
    preset: ThemePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "palette_card_${preset.id}"
) {
    val tokens = LocalAetherTokens.current
    val haptics = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (selected && !tokens.reducedMotion) 1.025f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "palette_card_scale"
    )
    val surfaceColor = Color(preset.previewSurfaceHex)
    val accentStart = Color(preset.previewAccentHex)
    val accentEnd = Color(preset.previewAccentEndHex)
    val titleColor = if (preset.isLight) Color(0xFF14181F) else Color(0xFFF3F6FA)
    val subColor = if (preset.isLight) Color(0xFF435061) else Color(0xFF9FB0C4)
    val innerBorder = if (preset.isLight) Color(0xFF0F172A).copy(alpha = 0.12f) else Color.White.copy(alpha = 0.14f)

    Surface(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = if (selected) 10.dp else 3.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = if (selected) accentStart.copy(alpha = 0.40f) else Color.Black.copy(alpha = 0.28f),
                spotColor = if (selected) accentStart.copy(alpha = 0.40f) else Color.Black.copy(alpha = 0.28f)
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable {
                if (!tokens.reducedMotion) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = surfaceColor,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentStart else innerBorder
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(accentStart, accentEnd)))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        preset == ThemePreset.OLED_PITCH_BLACK -> "AMOLED"
                        preset.isLight -> "Light"
                        else -> "Dark"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = subColor,
                    maxLines = 1
                )
            }
            AnimatedVisibility(
                visible = selected,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = accentStart,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
