package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

fun buildAetherShapes(cornerRadiusDp: Float): Shapes {
    val r = cornerRadiusDp.coerceIn(0f, 28f)
    return Shapes(
        extraSmall = RoundedCornerShape((r * 0.35f).dp),
        small = RoundedCornerShape((r * 0.6f).dp),
        medium = RoundedCornerShape(r.dp),
        large = RoundedCornerShape((r * 1.15f).coerceAtMost(32f).dp),
        extraLarge = RoundedCornerShape((r * 1.4f).coerceAtMost(36f).dp)
    )
}
