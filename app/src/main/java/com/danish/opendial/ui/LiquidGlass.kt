package com.danish.opendial.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Liquid Glass 2.0 surface used by the incoming-call controls, navigation chrome, and previews:
 * multi-stop translucent glass fill, diagonal directional specular catch-light sheen
 * (top-left → transparent mid → soft bottom-right bounce), and a crisp directional rim border.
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
                Color.White.copy(alpha = (alpha * 1.45f).coerceAtMost(0.58f)),
                Color.White.copy(alpha = alpha * 0.72f),
                Color.White.copy(alpha = alpha * 0.42f),
                Color.White.copy(alpha = alpha * 0.88f)
            )
        ),
        shape
    )
    .background(
        Brush.linearGradient(
            0.00f to Color.White.copy(alpha = (alpha * 1.25f).coerceAtMost(0.32f)),
            0.30f to Color.White.copy(alpha = (alpha * 0.32f).coerceAtMost(0.10f)),
            0.55f to Color.Transparent,
            0.82f to Color.White.copy(alpha = (alpha * 0.16f).coerceAtMost(0.06f)),
            1.00f to Color.White.copy(alpha = (alpha * 0.52f).coerceAtMost(0.14f)),
            start = Offset.Zero,
            end = Offset.Infinite
        ),
        shape
    )
    .border(
        width = borderWidth,
        brush = Brush.linearGradient(
            0.00f to Color.White.copy(alpha = (borderAlpha * 1.08f).coerceAtMost(0.95f)),
            0.26f to Color.White.copy(alpha = borderAlpha * 0.42f),
            0.54f to Color.White.copy(alpha = borderAlpha * 0.12f),
            0.82f to Color.White.copy(alpha = borderAlpha * 0.30f),
            1.00f to Color.White.copy(alpha = borderAlpha * 0.62f),
            start = Offset.Zero,
            end = Offset.Infinite
        ),
        shape = shape
    )

/**
 * Liquid Glass 2.0 card tuned for home/profile surfaces in both themes:
 * - Light Glass: PhoneX frosted milky ice with cool slate-ice rim depth.
 * - Dark/AMOLED Glass: smoky obsidian crystal with crisp directional catch-light.
 */
internal fun Modifier.liquidGlassCard(
    shape: Shape,
    darkTheme: Boolean,
    accentTint: Color? = null,
    borderWidth: Dp = 1.dp
): Modifier {
    val baseFill = if (darkTheme) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF202736).copy(alpha = 0.72f),
                Color(0xFF131822).copy(alpha = 0.62f),
                Color(0xFF0E121A).copy(alpha = 0.70f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.92f),
                Color(0xFFF3F7FD).copy(alpha = 0.80f),
                Color(0xFFEBF2FC).copy(alpha = 0.86f)
            )
        )
    }
    val specularSheen = if (darkTheme) {
        Brush.linearGradient(
            0.00f to Color.White.copy(alpha = 0.16f),
            0.28f to Color.White.copy(alpha = 0.05f),
            0.56f to Color.Transparent,
            0.84f to Color.White.copy(alpha = 0.03f),
            1.00f to Color.White.copy(alpha = 0.08f),
            start = Offset.Zero,
            end = Offset.Infinite
        )
    } else {
        Brush.linearGradient(
            0.00f to Color.White.copy(alpha = 0.65f),
            0.32f to Color.White.copy(alpha = 0.16f),
            0.58f to Color.Transparent,
            1.00f to Color.White.copy(alpha = 0.28f),
            start = Offset.Zero,
            end = Offset.Infinite
        )
    }
    val rimBorder = if (darkTheme) {
        Brush.linearGradient(
            0.00f to Color.White.copy(alpha = 0.34f),
            0.28f to (accentTint ?: Color.White).copy(alpha = 0.18f),
            0.56f to Color.White.copy(alpha = 0.06f),
            0.84f to Color.White.copy(alpha = 0.12f),
            1.00f to (accentTint ?: Color.White).copy(alpha = 0.24f),
            start = Offset.Zero,
            end = Offset.Infinite
        )
    } else {
        Brush.linearGradient(
            0.00f to Color.White.copy(alpha = 0.95f),
            0.32f to (accentTint ?: Color(0xFFB8CBE6)).copy(alpha = 0.42f),
            0.62f to Color(0xFF9FB4D4).copy(alpha = 0.26f),
            1.00f to (accentTint ?: Color.White).copy(alpha = 0.55f),
            start = Offset.Zero,
            end = Offset.Infinite
        )
    }
    return this
        .background(baseFill, shape)
        .then(
            if (accentTint != null) {
                Modifier.background(
                    Brush.linearGradient(
                        0.00f to accentTint.copy(alpha = if (darkTheme) 0.14f else 0.11f),
                        0.48f to accentTint.copy(alpha = if (darkTheme) 0.04f else 0.03f),
                        1.00f to accentTint.copy(alpha = if (darkTheme) 0.07f else 0.06f),
                        start = Offset.Zero,
                        end = Offset.Infinite
                    ),
                    shape
                )
            } else {
                Modifier
            }
        )
        .background(specularSheen, shape)
        .border(width = borderWidth, brush = rimBorder, shape = shape)
}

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
