package com.danish.opendial.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.danish.opendial.util.AnimatedThemeCatalog
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val TWO_PI = (2.0 * PI).toFloat()
private const val STATIC_PREVIEW_PHASE = 0.35f

@Composable
fun AnimatedCallBackground(
    themeId: String,
    modifier: Modifier = Modifier,
    animate: Boolean = true
) {
    val spec = remember(themeId) {
        AnimatedThemeCatalog.byId(themeId) ?: AnimatedThemeCatalog.themes.first()
    }
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "call_theme_${spec.id}")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = durationFor(spec.id),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
        animated
    } else {
        STATIC_PREVIEW_PHASE
    }

    val wavePath = remember { Path() }
    val base = remember(spec.baseHex) { Color(spec.baseHex) }
    val c1 = remember(spec.accent1Hex) { Color(spec.accent1Hex) }
    val c2 = remember(spec.accent2Hex) { Color(spec.accent2Hex) }
    val c3 = remember(spec.accent3Hex) { Color(spec.accent3Hex) }

    Canvas(modifier = modifier.clipToBounds()) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        drawRect(color = base)
        val angle = phase * TWO_PI
        when (spec.id) {
            "anim:aurora_flow" -> drawAuroraFlow(angle, c1, c2, c3)
            "anim:neon_pulse" -> drawNeonPulse(angle, c1, c2, c3)
            "anim:liquid_ocean" -> drawLiquidOcean(angle, wavePath, c1, c2, c3)
            "anim:sunset_silk" -> drawSunsetSilk(angle, c1, c2, c3)
            "anim:midnight_gold" -> drawMidnightGold(angle, c1, c2, c3)
            "anim:oled_orbit" -> drawOledOrbit(angle, c1, c2, c3)
            "anim:cyber_glow" -> drawCyberGlow(phase, angle, c1, c2, c3)
            "anim:pastel_glass" -> drawPastelGlass(angle, c1, c2, c3)
            else -> drawAuroraFlow(angle, c1, c2, c3)
        }
    }
}

private fun durationFor(id: String): Int = when (id) {
    "anim:neon_pulse" -> 10_000
    "anim:cyber_glow" -> 11_000
    "anim:liquid_ocean" -> 12_000
    "anim:aurora_flow", "anim:oled_orbit" -> 14_000
    "anim:sunset_silk" -> 15_000
    "anim:midnight_gold", "anim:pastel_glass" -> 16_000
    else -> 14_000
}

private fun DrawScope.drawAuroraFlow(
    angle: Float,
    emerald: Color,
    cyan: Color,
    indigo: Color
) {
    val w = size.width
    val h = size.height
    val maxDim = maxOf(w, h)

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(indigo.copy(alpha = 0.24f), Color.Transparent, emerald.copy(alpha = 0.14f))
        )
    )

    val ribbonSpecs = arrayOf(
        Triple(emerald, 0f, -24f + sin(angle) * 8f),
        Triple(cyan, 2.09f, -14f + cos(angle) * 10f),
        Triple(indigo, 4.18f, 18f + sin(angle + 1.2f) * 9f)
    )
    ribbonSpecs.forEachIndexed { idx, (color, offset, deg) ->
        val cx = w * (0.28f + 0.22f * idx + 0.16f * sin(angle + offset))
        val cy = h * (0.22f + 0.23f * idx + 0.08f * cos(angle + offset))
        val rx = maxDim * 0.72f
        val ry = maxDim * 0.28f
        rotate(degrees = deg, pivot = Offset(cx, cy)) {
            drawOval(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        color.copy(alpha = 0.44f),
                        color.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    start = Offset(cx - rx, cy),
                    end = Offset(cx + rx, cy)
                ),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f)
            )
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(cx, cy),
                radius = maxDim * 0.46f
            ),
            radius = maxDim * 0.46f,
            center = Offset(cx, cy)
        )
    }
}

private fun DrawScope.drawNeonPulse(
    angle: Float,
    magenta: Color,
    violet: Color,
    indigo: Color
) {
    val w = size.width
    val h = size.height
    val cx = w * (0.5f + 0.06f * sin(angle))
    val cy = h * (0.44f + 0.05f * cos(angle))
    val minDim = min(w, h)
    val pulse1 = 0.5f + 0.5f * sin(angle)
    val pulse2 = 0.5f + 0.5f * sin(angle + 2.1f)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(violet.copy(alpha = 0.42f), indigo.copy(alpha = 0.18f), Color.Transparent),
            center = Offset(cx, cy),
            radius = minDim * (0.72f + 0.22f * pulse2)
        ),
        radius = minDim * (0.72f + 0.22f * pulse2),
        center = Offset(cx, cy)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(magenta.copy(alpha = 0.50f), Color.Transparent),
            center = Offset(w * (0.5f - 0.14f * cos(angle)), h * (0.36f + 0.14f * sin(angle))),
            radius = minDim * (0.48f + 0.16f * pulse1)
        ),
        radius = minDim * (0.48f + 0.16f * pulse1),
        center = Offset(w * (0.5f - 0.14f * cos(angle)), h * (0.36f + 0.14f * sin(angle)))
    )

    val strokeWidth = maxOf(1.2f, minDim * 0.012f)
    for (i in 0..2) {
        val progress = ((angle / TWO_PI) + i / 3f) % 1f
        val ringRadius = minDim * (0.14f + progress * 0.62f)
        val alpha = (1f - progress) * 0.48f
        val ringColor = when (i) {
            0 -> magenta
            1 -> violet
            else -> indigo
        }
        drawCircle(
            color = ringColor.copy(alpha = alpha),
            radius = ringRadius,
            center = Offset(cx, cy),
            style = Stroke(width = strokeWidth)
        )
    }
}

private fun DrawScope.drawLiquidOcean(
    angle: Float,
    wavePath: Path,
    teal: Color,
    cerulean: Color,
    cobalt: Color
) {
    val w = size.width
    val h = size.height
    val maxDim = maxOf(w, h)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(teal.copy(alpha = 0.36f), Color.Transparent),
            center = Offset(w * (0.30f + 0.25f * sin(angle)), h * 0.18f),
            radius = maxDim * 0.56f
        ),
        radius = maxDim * 0.56f,
        center = Offset(w * (0.30f + 0.25f * sin(angle)), h * 0.18f)
    )

    val layers = arrayOf(
        Triple(cobalt.copy(alpha = 0.55f), 0.36f, 1f),
        Triple(cerulean.copy(alpha = 0.48f), 0.54f, -2f),
        Triple(teal.copy(alpha = 0.42f), 0.72f, 3f)
    )
    val steps = 20
    layers.forEachIndexed { idx, (color, baseYRatio, harmonic) ->
        val amp = h * (0.045f + idx * 0.008f)
        val phaseShift = angle * harmonic + idx * 1.4f
        wavePath.reset()
        wavePath.moveTo(0f, h)
        for (s in 0..steps) {
            val t = s / steps.toFloat()
            val x = w * t
            val y = h * baseYRatio +
                sin(t * TWO_PI + phaseShift) * amp +
                cos(t * TWO_PI * 2f - angle) * (amp * 0.32f)
            wavePath.lineTo(x, y)
        }
        wavePath.lineTo(w, h)
        wavePath.close()
        drawPath(
            path = wavePath,
            brush = Brush.verticalGradient(
                colors = listOf(color, color.copy(alpha = 0.14f)),
                startY = h * (baseYRatio - 0.1f),
                endY = h
            )
        )
    }
}

private fun DrawScope.drawSunsetSilk(
    angle: Float,
    coral: Color,
    amber: Color,
    rose: Color
) {
    val w = size.width
    val h = size.height
    val maxDim = maxOf(w, h)

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(rose.copy(alpha = 0.30f), coral.copy(alpha = 0.18f), Color.Transparent)
        )
    )

    val orbs = arrayOf(
        Triple(coral, Offset(w * (0.28f + 0.18f * sin(angle)), h * (0.28f + 0.10f * cos(angle))), 0.62f),
        Triple(amber, Offset(w * (0.74f - 0.18f * cos(angle)), h * (0.46f + 0.12f * sin(angle))), 0.56f),
        Triple(rose, Offset(w * (0.44f + 0.22f * cos(angle + 1.5f)), h * (0.72f - 0.10f * sin(angle))), 0.64f),
        Triple(amber, Offset(w * (0.62f + 0.14f * sin(angle + 3.0f)), h * (0.20f + 0.08f * cos(angle))), 0.40f)
    )
    orbs.forEach { (color, center, radiusRatio) ->
        val r = maxDim * radiusRatio
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.50f), color.copy(alpha = 0.14f), Color.Transparent),
                center = center,
                radius = r
            ),
            radius = r,
            center = center
        )
    }
}

private fun DrawScope.drawMidnightGold(
    angle: Float,
    gold: Color,
    champagne: Color,
    bronze: Color
) {
    val w = size.width
    val h = size.height
    val maxDim = maxOf(w, h)
    val sweep = 0.5f + 0.5f * cos(angle)

    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                bronze.copy(alpha = 0.22f),
                gold.copy(alpha = 0.34f),
                champagne.copy(alpha = 0.20f),
                Color.Transparent
            ),
            start = Offset(-w * 0.4f + sweep * w * 1.4f, -h * 0.2f),
            end = Offset(w * 0.4f + sweep * w * 1.4f, h * 1.1f)
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(gold.copy(alpha = 0.24f), Color.Transparent),
            center = Offset(w * (0.35f + 0.30f * sin(angle)), h * (0.24f + 0.14f * cos(angle))),
            radius = maxDim * 0.52f
        ),
        radius = maxDim * 0.52f,
        center = Offset(w * (0.35f + 0.30f * sin(angle)), h * (0.24f + 0.14f * cos(angle)))
    )

    val minDim = min(w, h)
    for (i in 0 until 8) {
        val seed = i * 1.73f
        val mx = w * (0.12f + ((i * 0.137f + 0.08f * sin(angle + seed)) % 0.78f).let { if (it < 0f) it + 0.78f else it })
        val my = h * (0.12f + ((i * 0.193f + 0.06f * cos(angle + seed * 1.3f)) % 0.78f).let { if (it < 0f) it + 0.78f else it })
        val alpha = 0.24f + 0.40f * (0.5f + 0.5f * sin(angle * 2f + seed))
        val r = maxOf(1.2f, minDim * (0.008f + (i % 3) * 0.004f))
        drawCircle(color = champagne.copy(alpha = alpha), radius = r, center = Offset(mx, my))
    }
}

private fun DrawScope.drawOledOrbit(
    angle: Float,
    sky: Color,
    lavender: Color,
    silver: Color
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.46f
    val minDim = min(w, h)
    val strokeW = maxOf(1f, minDim * 0.0075f)

    // Faint central halo keeps pure #000000 OLED canvas mostly turned off.
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(sky.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(cx, cy),
            radius = minDim * 0.38f
        ),
        radius = minDim * 0.38f,
        center = Offset(cx, cy)
    )

    val orbits = arrayOf(
        Triple(sky, 0.28f, 1f),
        Triple(lavender, 0.40f, -1f),
        Triple(silver, 0.52f, 2f)
    )
    orbits.forEachIndexed { idx, (color, ratio, dir) ->
        val rx = minDim * ratio
        val ry = minDim * (ratio * (0.64f + idx * 0.08f))
        val tilt = -28f + idx * 32f
        val nodeAngle = angle * dir + idx * 2.1f
        val nx = cx + cos(nodeAngle) * rx
        val ny = cy + sin(nodeAngle) * ry

        rotate(degrees = tilt, pivot = Offset(cx, cy)) {
            drawOval(
                color = color.copy(alpha = 0.30f - idx * 0.05f),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = strokeW)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.85f), Color.Transparent),
                    center = Offset(nx, ny),
                    radius = maxOf(4f, minDim * 0.065f)
                ),
                radius = maxOf(4f, minDim * 0.065f),
                center = Offset(nx, ny)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.92f),
                radius = maxOf(1.6f, minDim * 0.014f),
                center = Offset(nx, ny)
            )
        }
    }
}

private fun DrawScope.drawCyberGlow(
    phase: Float,
    angle: Float,
    cyan: Color,
    blue: Color,
    violet: Color
) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.54f
    val pulse = 0.5f + 0.5f * sin(angle)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                cyan.copy(alpha = 0.38f + 0.14f * pulse),
                blue.copy(alpha = 0.24f),
                Color.Transparent
            ),
            center = Offset(w * 0.5f, horizonY),
            radius = maxOf(w, h) * 0.55f
        ),
        radius = maxOf(w, h) * 0.55f,
        center = Offset(w * 0.5f, horizonY)
    )
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(violet.copy(alpha = 0.24f), Color.Transparent),
            startY = 0f,
            endY = horizonY
        )
    )

    val lineWidth = maxOf(0.8f, min(w, h) * 0.006f)
    // Perspective vertical grid rays converging on horizon center.
    val rayCount = 8
    for (i in -rayCount..rayCount) {
        val bottomX = w * 0.5f + i * (w * 0.16f)
        drawLine(
            color = cyan.copy(alpha = 0.26f),
            start = Offset(w * 0.5f, horizonY),
            end = Offset(bottomX, h),
            strokeWidth = lineWidth,
            cap = StrokeCap.Round
        )
    }

    // Scrolling perspective horizontal bars.
    val barCount = 7
    val floorHeight = h - horizonY
    for (i in 0 until barCount) {
        val t = (i + phase) / barCount.toFloat()
        val y = horizonY + t * t * floorHeight
        drawLine(
            color = blue.copy(alpha = 0.18f + t * 0.42f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = lineWidth * (0.8f + t * 0.8f)
        )
    }

    // Glowing horizon seam.
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, cyan.copy(alpha = 0.85f), Color.Transparent)
        ),
        start = Offset(0f, horizonY),
        end = Offset(w, horizonY),
        strokeWidth = maxOf(1.5f, lineWidth * 2.2f)
    )
}

private fun DrawScope.drawPastelGlass(
    angle: Float,
    pink: Color,
    ice: Color,
    lilac: Color
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)

    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                lilac.copy(alpha = 0.28f),
                ice.copy(alpha = 0.16f),
                pink.copy(alpha = 0.24f)
            )
        )
    )

    val bubbles = arrayOf(
        Triple(pink, Offset(w * (0.26f + 0.10f * sin(angle)), h * (0.24f + 0.08f * cos(angle))), 0.30f),
        Triple(ice, Offset(w * (0.76f - 0.12f * cos(angle)), h * (0.34f + 0.10f * sin(angle))), 0.26f),
        Triple(lilac, Offset(w * (0.42f + 0.14f * cos(angle + 1.8f)), h * (0.62f + 0.09f * sin(angle))), 0.34f),
        Triple(pink, Offset(w * (0.74f + 0.08f * sin(angle + 3.1f)), h * (0.78f - 0.07f * cos(angle))), 0.22f),
        Triple(ice, Offset(w * (0.22f + 0.09f * cos(angle + 4.2f)), h * (0.80f + 0.06f * sin(angle))), 0.20f)
    )
    val rimWidth = maxOf(0.9f, minDim * 0.008f)
    bubbles.forEach { (color, center, ratio) ->
        val r = minDim * ratio
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.40f),
                    color.copy(alpha = 0.44f),
                    color.copy(alpha = 0.12f)
                ),
                center = Offset(center.x - r * 0.28f, center.y - r * 0.28f),
                radius = r * 1.18f
            ),
            radius = r,
            center = center
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.30f),
            radius = r,
            center = center,
            style = Stroke(width = rimWidth)
        )
    }
}
