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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.core.config.DesignStylePreset
import com.example.ui.theme.LocalAetherTokens
import com.example.ui.theme.LocalBrowserPreferences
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
        else -> cornerRadiusDp ?: tokens.cornerRadiusDp
    }
    val shape = RoundedCornerShape(radius.dp)
    val bg = backgroundColor ?: tokens.glassSurface
    val border = borderColor ?: tokens.hairlineBorder
    val borderWidth = if (tokens.designStyle == DesignStylePreset.MINIMAL_ZEN && borderColor == null) 0.dp else tokens.borderWidthDp.coerceAtLeast(0.5f).dp
    val pad = contentPadding ?: (16f * tokens.densityMode.paddingScale).dp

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
            tonalElevation = if (tokens.designStyle == DesignStylePreset.MATERIAL_SOFT) 2.dp else 0.dp
        ) {
            Box(
                modifier = clickModifier.padding(pad),
                content = content
            )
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
