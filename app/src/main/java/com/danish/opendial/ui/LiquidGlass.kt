package com.danish.opendial.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Liquid-glass surface used by the incoming-call controls and their settings live previews:
 * layered translucent vertical gradients for a glassy fill plus a bright top-edge border
 * that fades through the middle and catches a little light again at the bottom.
 */
internal fun Modifier.liquidGlassSurface(
    shape: Shape,
    alpha: Float = 0.16f,
    borderAlpha: Float = 0.55f,
    borderWidth: Dp = 1.2.dp
): Modifier = this
    .background(
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = (alpha * 1.35f).coerceAtMost(0.55f)),
                Color.White.copy(alpha = alpha * 0.55f),
                Color.White.copy(alpha = alpha * 0.85f)
            )
        ),
        shape
    )
    .background(
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.16f),
                Color.Transparent,
                Color.White.copy(alpha = 0.05f)
            )
        ),
        shape
    )
    .border(
        width = borderWidth,
        brush = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = borderAlpha),
                Color.White.copy(alpha = borderAlpha * 0.18f),
                Color.White.copy(alpha = borderAlpha * 0.50f)
            )
        ),
        shape = shape
    )

/**
 * Coloured liquid-glass fill for answer/decline buttons: a top-lit gradient of the accent
 * colour, darker at the base, with a glossy rim highlight.
 */
internal fun Modifier.liquidColorFill(
    color: Color,
    shape: Shape,
    borderAlpha: Float = 0.68f,
    borderWidth: Dp = 1.5.dp
): Modifier = this
    .background(
        Brush.verticalGradient(
            listOf(
                lerp(color, Color.White, 0.38f),
                color,
                lerp(color, Color.Black, 0.22f)
            )
        ),
        shape
    )
    .border(
        width = borderWidth,
        brush = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = borderAlpha),
                Color.White.copy(alpha = 0.12f),
                color.copy(alpha = 0.45f)
            )
        ),
        shape = shape
    )
