package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.config.ButtonStylePreset
import com.example.core.config.DesignStylePreset
import com.example.ui.theme.LocalAetherTokens
import com.example.ui.theme.LocalBrowserPreferences
import com.example.ui.theme.LuxuryPalettes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Unified surface primitive dynamically honoring active DesignStylePreset
 * (Glassmorphism, Minimalist/Zen, Soft Tonal, Neobrutalism hard shadow, Cyberpunk sharp borders).
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadiusDp: Float? = null,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalAetherTokens.current
    val prefs = LocalBrowserPreferences.current
    val haptics = LocalHapticFeedback.current
    val radius = when (tokens.designStyle) {
        DesignStylePreset.CYBERPUNK_TERMINAL -> 0f
        DesignStylePreset.NEOBRUTALISM -> (cornerRadiusDp ?: tokens.cornerRadiusDp).coerceAtMost(10f)
        DesignStylePreset.EDITORIAL_MINIMAL -> (cornerRadiusDp ?: tokens.cornerRadiusDp).coerceAtMost(12f)
        DesignStylePreset.LIQUID_GLASS -> cornerRadiusDp ?: tokens.cornerRadiusDp.coerceAtLeast(20f)
        else -> cornerRadiusDp ?: tokens.cornerRadiusDp
    }
    val shape = RoundedCornerShape(radius.dp)
    val bg = backgroundColor ?: tokens.glassSurface
    val border = borderColor ?: tokens.hairlineBorder
    val borderWidth = if (tokens.designStyle == DesignStylePreset.MINIMAL_ZEN && borderColor == null) 0.dp else tokens.borderWidthDp.coerceAtLeast(0.5f).dp
    val pad = contentPadding ?: (16f * tokens.densityMode.paddingScale).dp
    val hasSpecularRim = tokens.designStyle == DesignStylePreset.LIQUID_GLASS ||
        tokens.designStyle == DesignStylePreset.GLASSMORPHISM_2 ||
        tokens.designStyle == DesignStylePreset.METALLIC_EXPRESSIVE

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed && !tokens.reducedMotion) 0.975f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "glass_card_scale"
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(color = tokens.primaryAccent.copy(alpha = 0.2f)),
            onClick = {
                if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        )
    } else {
        Modifier
    }

    Box(modifier = modifier.scale(scale)) {
        if (tokens.hardShadowOffsetDp > 0f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = tokens.hardShadowOffsetDp.dp, y = tokens.hardShadowOffsetDp.dp)
                    .clip(shape)
                    .background(if (tokens.isLight) Color(0xFF0B0E14) else tokens.primaryAccent.copy(alpha = 0.55f))
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = bg,
            border = if (borderWidth > 0.dp) BorderStroke(borderWidth, border) else null,
            tonalElevation = when (tokens.designStyle) {
                DesignStylePreset.MATERIAL_SOFT, DesignStylePreset.METALLIC_EXPRESSIVE -> 2.dp
                else -> 0.dp
            }
        ) {
            Box(
                modifier = Modifier
                    .drawWithContent {
                        drawContent()
                        if (hasSpecularRim) {
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        tokens.specularHighlight,
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(radius.coerceAtLeast(12f), 1.5f),
                                end = Offset(size.width - radius.coerceAtLeast(12f), 1.5f),
                                strokeWidth = 1.6f
                            )
                        }
                    }
                    .then(clickModifier)
                    .padding(pad),
                content = content
            )
        }
    }
}

/**
 * Customizable action button honoring user-selected button shape, surface style, height
 * (strictly enforcing >= 48.dp touch target), optional AI emerald lining, and smooth spring press.
 */
@Composable
fun AetherActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color? = null,
    content: @Composable RowScope.() -> Unit
) {
    val tokens = LocalAetherTokens.current
    val prefs = LocalBrowserPreferences.current
    val haptics = LocalHapticFeedback.current
    val accent = accentColor ?: tokens.primaryAccent
    val shape = RoundedCornerShape(tokens.buttonShapePreset.radiusDp.dp)
    val minHeight = tokens.buttonHeightDp.coerceAtLeast(48).dp

    val containerColor = when (tokens.buttonStylePreset) {
        ButtonStylePreset.FILLED -> if (enabled) accent else tokens.elevatedSurface
        ButtonStylePreset.TONAL -> if (enabled) accent.copy(alpha = if (tokens.isLight) 0.14f else 0.18f) else tokens.elevatedSurface
        ButtonStylePreset.OUTLINED -> Color.Transparent
        ButtonStylePreset.LIQUID_GLASS -> tokens.glassSurface.copy(alpha = maxOf(tokens.glassSurface.alpha, 0.88f))
    }
    val contentColor = when (tokens.buttonStylePreset) {
        ButtonStylePreset.FILLED -> if (enabled) LuxuryPalettes.accessibleOnColor(accent) else tokens.textTertiary
        ButtonStylePreset.TONAL -> if (enabled) (if (tokens.isLight) tokens.textPrimary else accent) else tokens.textTertiary
        ButtonStylePreset.OUTLINED -> if (enabled) tokens.textPrimary else tokens.textTertiary
        ButtonStylePreset.LIQUID_GLASS -> if (enabled) tokens.textPrimary else tokens.textTertiary
    }
    val borderStroke = when (tokens.buttonStylePreset) {
        ButtonStylePreset.FILLED -> if (tokens.aiAccentLining && enabled) {
            BorderStroke(0.9.dp, tokens.aiLiningColor.copy(alpha = 0.45f))
        } else null
        ButtonStylePreset.TONAL -> BorderStroke(0.8.dp, accent.copy(alpha = if (enabled) 0.35f else 0.12f))
        ButtonStylePreset.OUTLINED -> BorderStroke(1.2.dp, if (enabled) accent.copy(alpha = 0.72f) else tokens.hairlineBorder)
        ButtonStylePreset.LIQUID_GLASS -> BorderStroke(
            1.dp,
            if (tokens.aiAccentLining && enabled) tokens.aiLiningColor.copy(alpha = 0.50f) else tokens.specularHighlight
        )
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !tokens.reducedMotion) 0.965f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "aether_btn_scale"
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = minHeight),
        shape = shape,
        color = containerColor,
        border = borderStroke
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeight)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(color = contentColor.copy(alpha = 0.18f)),
                    onClick = {
                        if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                )
                .drawWithContent {
                    drawContent()
                    if (tokens.buttonStylePreset == ButtonStylePreset.LIQUID_GLASS && enabled) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, tokens.specularHighlight, Color.Transparent)
                            ),
                            start = Offset(18f, 1.5f),
                            end = Offset(size.width - 18f, 1.5f),
                            strokeWidth = 1.6f
                        )
                    }
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                content()
            }
        }
    }
}

@Composable
fun HairlineDivider(modifier: Modifier = Modifier) {
    val tokens = LocalAetherTokens.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .background(tokens.hairlineBorder.copy(alpha = if (tokens.designStyle == DesignStylePreset.MINIMAL_ZEN) 0.4f else 1f))
    )
}

/**
 * Refined geometric Hexagonal "A" magnifying-glass monogram for Ayush Khoj.
 * Pure vector line-art with metallic ice-blue gradient stroke and NO harsh outer box or heavy glow.
 */
@Composable
fun BrandEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val tokens = LocalAetherTokens.current
    val cd = stringResource(R.string.cd_app_emblem)
    val strokeStart = if (tokens.isLight) tokens.primaryAccent else Color(0xFFE2E8F0)
    val strokeEnd = tokens.primaryAccent
    val accentCyan = tokens.secondaryAccent

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = cd }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.40f

        val strokeGrad = Brush.linearGradient(
            colors = listOf(strokeStart, strokeEnd, accentCyan),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        )

        // Precision flat-top hexagonal lens frame (clean line-art, no solid outer box)
        val hexPath = Path().apply {
            for (i in 0 until 6) {
                val angle = (i * 60.0 - 90.0) * (PI / 180.0)
                val px = cx + r * cos(angle).toFloat()
                val py = cy + r * sin(angle).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(
            path = hexPath,
            brush = strokeGrad,
            style = Stroke(width = r * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Subtle inner lens ring
        drawCircle(
            color = strokeEnd.copy(alpha = if (tokens.isLight) 0.18f else 0.22f),
            radius = r * 0.64f,
            center = Offset(cx, cy),
            style = Stroke(width = r * 0.045f)
        )

        // Geometric "A" monogram
        val peakPath = Path().apply {
            moveTo(cx - r * 0.30f, cy + r * 0.28f)
            lineTo(cx, cy - r * 0.36f)
            lineTo(cx + r * 0.30f, cy + r * 0.28f)
        }
        drawPath(
            path = peakPath,
            color = if (tokens.isLight) Color(0xFF0F172A) else Color(0xFFF8FAFC),
            style = Stroke(width = r * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Crisp crossbar of the "A"
        drawLine(
            brush = strokeGrad,
            start = Offset(cx - r * 0.14f, cy + r * 0.06f),
            end = Offset(cx + r * 0.14f, cy + r * 0.06f),
            strokeWidth = r * 0.075f,
            cap = StrokeCap.Round
        )

        // Clean magnifying-glass stem anchored at lower-right vertex
        drawLine(
            brush = strokeGrad,
            start = Offset(cx + r * 0.44f, cy + r * 0.44f),
            end = Offset(cx + r * 0.72f, cy + r * 0.72f),
            strokeWidth = r * 0.095f,
            cap = StrokeCap.Round
        )
    }
}
