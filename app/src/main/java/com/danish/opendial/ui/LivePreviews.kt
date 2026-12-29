package com.danish.opendial.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import com.danish.opendial.R
import com.danish.opendial.data.Favourite
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.ui.theme.CallGreen
import com.danish.opendial.ui.theme.CallRed
import com.danish.opendial.ui.theme.LocalAccentColor
import com.danish.opendial.ui.theme.PickupAnswerDeep
import com.danish.opendial.ui.theme.PickupAnswerGreen
import com.danish.opendial.ui.theme.PickupAnswerLight
import com.danish.opendial.ui.theme.PickupDeclineDeep
import com.danish.opendial.ui.theme.PickupDeclineLight
import com.danish.opendial.ui.theme.PickupDeclineRed
import com.danish.opendial.util.AnswerGestureResolve
import com.danish.opendial.util.PhoneUtils

/**
 * Shared "live preview" card used by every customization screen. The [label] sits above
 * the rounded preview surface and [content] draws the miniature UI that reacts to the
 * current controls.
 */
@Composable
fun LivePreviewCard(
    label: String,
    modifier: Modifier = Modifier,
    height: Dp = 190.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
            content = content
        )
    }
}

// ---- incoming call preview ------------------------------------------------

@Composable
private fun PreviewCircle(
    @DrawableRes iconRes: Int,
    bg: Color,
    size: Dp,
    iconSize: Dp,
    label: String? = null
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(size)
                .shadow(
                    elevation = 6.dp,
                    shape = CircleShape,
                    ambientColor = bg.copy(alpha = 0.50f),
                    spotColor = bg.copy(alpha = 0.65f)
                )
                .clip(CircleShape)
                .liquidColorFill(bg, CircleShape, borderWidth = 1.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.Transparent,
                            Color.Transparent
                        )
                    ),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(iconRes),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(iconSize)
            )
        }
        if (label != null) {
            Text(
                label,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GestureHintLine(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    emphasis: Float = 0f,
    alpha: Float = 1f
) {
    val shape = RoundedCornerShape(50)
    val e = emphasis.coerceIn(0f, 1f)
    val deep = lerp(color, Color.Black, 0.28f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .graphicsLayer {
                this.alpha = alpha
                val s = 1f + 0.05f * e
                scaleX = s
                scaleY = s
            }
            .shadow(
                elevation = (if (compact) 1.dp else 2.dp) + 2.dp * e,
                shape = shape,
                ambientColor = color.copy(alpha = 0.55f + 0.25f * e),
                spotColor = color.copy(alpha = 0.65f + 0.25f * e)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent)),
                shape
            )
            .background(
                Brush.verticalGradient(
                    listOf(
                        color.copy(alpha = 0.52f + 0.24f * e),
                        deep.copy(alpha = 0.50f + 0.22f * e)
                    )
                ),
                shape
            )
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.78f),
                        color.copy(alpha = 0.50f + 0.35f * e),
                        Color.White.copy(alpha = 0.22f)
                    )
                ),
                shape = shape
            )
            .padding(horizontal = if (compact) 6.dp else 7.dp, vertical = if (compact) 2.dp else 3.dp)
    ) {
        if (!compact) {
            Box(
                Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(lerp(color, Color.White, 0.60f))
            )
            Spacer(Modifier.width(3.dp))
        }
        Text(
            text = text,
            color = Color.White,
            fontSize = if (compact) 6.5.sp else 7.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/**
 * Mini open gesture stage matching the real beta.6 pickup control: no rectangular panel,
 * floating glass chips that fade as the knob travels, radial glow and a glossy colour-shifting
 * orb (green for answer, red while heading to decline). Slide up + Decline shows a compact red pill.
 */
@Composable
private fun PreviewSwipeStage(gesture: String) {
    val density = LocalDensity.current
    val isHorizontal = gesture == "swipe_right" || gesture == "swipe_left"
    val isAny = gesture == "swipe_any"
    val isUpOnly = gesture == "swipe_up_only"
    val stageHeight = when {
        isHorizontal -> 60.dp
        isAny -> 94.dp
        isUpOnly -> 84.dp
        else -> 88.dp
    }
    val travelX = with(density) { 20.dp.toPx() }
    val travelY = with(density) { 8.dp.toPx() }
    val hintFade = with(density) { 7.dp.toPx() }
    val directions = remember(gesture) { AnswerGestureResolve.demoDirections(gesture) }
    val offset = remember(gesture) { Animatable(Offset.Zero, Offset.VectorConverter) }
    LaunchedEffect(gesture) {
        if (directions.isEmpty()) return@LaunchedEffect
        while (true) {
            for ((dx, dy) in directions) {
                offset.animateTo(
                    Offset(dx * travelX, dy * travelY),
                    animationSpec = tween(durationMillis = 640, easing = FastOutSlowInEasing)
                )
                delay(220)
                offset.animateTo(
                    Offset.Zero,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
                delay(320)
            }
        }
    }
    val pulseTransition = rememberInfiniteTransition(label = "previewSwipePulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.40f,
        animationSpec = infiniteRepeatable(animation = tween(1500), repeatMode = RepeatMode.Restart),
        label = "previewSwipePulseScale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.34f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(animation = tween(1500), repeatMode = RepeatMode.Restart),
        label = "previewSwipePulseAlpha"
    )
    val drag = offset.value
    val topEmphasis = (-drag.y / travelY).coerceIn(0f, 1f)
    val bottomEmphasis = (drag.y / travelY).coerceIn(0f, 1f)
    val startEmphasis = (-drag.x / travelX).coerceIn(0f, 1f)
    val endEmphasis = (drag.x / travelX).coerceIn(0f, 1f)
    val answerEmphasis = when (gesture) {
        "swipe_up", "swipe_up_only" -> topEmphasis
        "swipe_right" -> endEmphasis
        "swipe_left" -> startEmphasis
        "swipe_any" -> maxOf(topEmphasis, endEmphasis)
        else -> 0f
    }
    val declineEmphasis = when (gesture) {
        "swipe_up" -> bottomEmphasis
        "swipe_right" -> startEmphasis
        "swipe_left" -> endEmphasis
        "swipe_any" -> maxOf(bottomEmphasis, startEmphasis)
        else -> 0f
    }
    val hintAlpha = (1f - drag.getDistance() / hintFade).coerceIn(0f, 1f)
    val knobLight = lerp(PickupAnswerLight, PickupDeclineLight, declineEmphasis)
    val knobMain = lerp(PickupAnswerGreen, PickupDeclineRed, declineEmphasis)
    val knobDeep = lerp(PickupAnswerDeep, PickupDeclineDeep, declineEmphasis)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stageHeight),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(126.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                knobMain.copy(alpha = 0.20f + 0.22f * maxOf(answerEmphasis, declineEmphasis)),
                                Color.Transparent
                            )
                        ),
                        CircleShape
                    )
            )
            when (gesture) {
                "swipe_up" -> {
                    GestureHintLine(
                        "↑  Swipe up to answer",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.TopCenter).padding(top = 2.dp),
                        emphasis = topEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintLine(
                        "↓  Swipe down to decline",
                        PickupDeclineRed,
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp),
                        emphasis = bottomEmphasis,
                        alpha = hintAlpha
                    )
                }
                "swipe_up_only" -> {
                    GestureHintLine(
                        "↑  Slide up to answer",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.TopCenter).padding(top = 2.dp),
                        emphasis = topEmphasis,
                        alpha = hintAlpha
                    )
                }
                "swipe_right" -> {
                    GestureHintLine(
                        "←  Decline",
                        PickupDeclineRed,
                        Modifier.align(Alignment.CenterStart).padding(start = 6.dp),
                        compact = true,
                        emphasis = startEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintLine(
                        "Answer  →",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.CenterEnd).padding(end = 6.dp),
                        compact = true,
                        emphasis = endEmphasis,
                        alpha = hintAlpha
                    )
                }
                "swipe_left" -> {
                    GestureHintLine(
                        "←  Answer",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.CenterStart).padding(start = 6.dp),
                        compact = true,
                        emphasis = startEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintLine(
                        "Decline  →",
                        PickupDeclineRed,
                        Modifier.align(Alignment.CenterEnd).padding(end = 6.dp),
                        compact = true,
                        emphasis = endEmphasis,
                        alpha = hintAlpha
                    )
                }
                "swipe_any" -> {
                    GestureHintLine(
                        "↑  Answer",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.TopCenter).padding(top = 2.dp),
                        emphasis = topEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintLine(
                        "↓  Decline",
                        PickupDeclineRed,
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp),
                        emphasis = bottomEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintLine(
                        "←  Decline",
                        PickupDeclineRed,
                        Modifier.align(Alignment.CenterStart).padding(start = 6.dp),
                        compact = true,
                        emphasis = startEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintLine(
                        "Answer  →",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.CenterEnd).padding(end = 6.dp),
                        compact = true,
                        emphasis = endEmphasis,
                        alpha = hintAlpha
                    )
                }
            }
            Box(
                modifier = Modifier.offset { IntOffset(drag.x.roundToInt(), drag.y.roundToInt()) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(knobMain.copy(alpha = 0.13f))
                        .border(1.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                )
                Box(
                    Modifier
                        .size(34.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(knobMain.copy(alpha = pulseAlpha))
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            ambientColor = knobMain.copy(alpha = 0.60f),
                            spotColor = knobDeep.copy(alpha = 0.75f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(listOf(knobLight, knobMain, knobDeep)),
                            CircleShape
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.82f),
                                    Color.White.copy(alpha = 0.14f),
                                    knobDeep.copy(alpha = 0.50f)
                                )
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(if (declineEmphasis >= 0.45f) R.drawable.ic_call_end else R.drawable.ic_call),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
        if (isUpOnly) {
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .height(20.dp)
                    .widthIn(min = 58.dp)
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape(50),
                        ambientColor = PickupDeclineRed.copy(alpha = 0.55f),
                        spotColor = PickupDeclineDeep.copy(alpha = 0.65f)
                    )
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(listOf(PickupDeclineLight, PickupDeclineRed, PickupDeclineDeep)),
                        RoundedCornerShape(50)
                    )
                    .border(0.8.dp, Color.White.copy(alpha = 0.50f), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_call_end),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(9.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text("Decline", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PreviewAuraButton(
    @DrawableRes iconRes: Int,
    label: String,
    color: Color
) {
    val transition = rememberInfiniteTransition(label = "previewAura")
    val haloAlpha by transition.animateFloat(
        initialValue = 0.15f * 0.35f,
        targetValue = 0.6f * 0.35f,
        animationSpec = infiniteRepeatable(animation = tween(1400), repeatMode = RepeatMode.Reverse),
        label = "previewAuraAlpha"
    )
    val haloScale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(animation = tween(1400), repeatMode = RepeatMode.Reverse),
        label = "previewAuraScale"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(58.dp)
                    .graphicsLayer {
                        scaleX = haloScale
                        scaleY = haloScale
                    }
                    .clip(CircleShape)
                    .background(color.copy(alpha = haloAlpha))
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = CircleShape,
                        ambientColor = color.copy(alpha = 0.50f),
                        spotColor = color.copy(alpha = 0.65f)
                    )
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.24f), CircleShape)
                    .background(Color.White.copy(alpha = 0.08f), CircleShape)
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.62f),
                                color.copy(alpha = 0.28f),
                                Color.White.copy(alpha = 0.20f)
                            )
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(iconRes), null, tint = color, modifier = Modifier.size(17.dp))
            }
        }
        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 9.sp, fontWeight = FontWeight.Medium)
    }
}

/** Miniature incoming-call controls matching the real in-call screen for the chosen style and gesture. */
@Composable
private fun PreviewCallControls(style: String, gesture: String) {
    val effective = AnswerGestureResolve.resolve(gesture, style)
    if (effective == "glide") {
        PreviewGlideAnswer()
        return
    }
    if (effective != "buttons") {
        PreviewSwipeStage(effective)
        return
    }

    when (style) {
        "liquid_glass" -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val glassTransition = rememberInfiniteTransition(label = "previewGlassShimmer")
            val shimmer by glassTransition.animateFloat(
                initialValue = -0.4f,
                targetValue = 1.4f,
                animationSpec = infiniteRepeatable(animation = tween(2200, easing = LinearEasing)),
                label = "previewGlassShimmerValue"
            )
            PreviewGlassPill(R.drawable.ic_call_end, "Decline", CallRed, shimmer)
            PreviewGlassPill(R.drawable.ic_call, "Answer", CallGreen, shimmer)
        }
        "slider" -> PreviewSlider()
        "glow" -> PreviewGlowLight()
        "banner" -> PreviewBanner()
        "aura" -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PreviewAuraButton(R.drawable.ic_call_end, "Decline", CallRed)
            PreviewAuraButton(R.drawable.ic_call, "Answer", CallGreen)
        }
        "compact" -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PreviewCircle(R.drawable.ic_call_end, CallRed, 30.dp, 13.dp)
            PreviewCircle(R.drawable.ic_call, CallGreen, 30.dp, 13.dp)
        }
        "fullscreen" -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PreviewCircle(R.drawable.ic_call_end, CallRed, 44.dp, 19.dp, "Decline")
            PreviewCircle(R.drawable.ic_call, CallGreen, 44.dp, 19.dp, "Answer")
        }
        else -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PreviewCircle(R.drawable.ic_call_end, CallRed, 38.dp, 16.dp, "Decline")
            PreviewCircle(R.drawable.ic_call, CallGreen, 38.dp, 16.dp, "Answer")
        }
    }
}

/** Mini glass "slide to answer" bar with a white knob and green phone icon. */
@Composable
private fun PreviewGlideAnswer() {
    val density = LocalDensity.current
    val knobSize = 26.dp
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val limit = (maxWidth - knobSize - 10.dp).coerceAtLeast(40.dp)
        val limitPx = with(density) { limit.toPx() }
        val transition = rememberInfiniteTransition(label = "previewGlide")
        val progress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "previewGlideProgress"
        )
        val shape = RoundedCornerShape(18.dp)
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(shape)
                    .liquidGlassSurface(shape, alpha = 0.16f, borderAlpha = 0.55f, borderWidth = 1.dp)
                    .background(
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.04f))),
                        shape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "slide to answer",
                    color = Color.White.copy(alpha = (0.82f - 0.56f * progress).coerceAtLeast(0.24f)),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 16.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 5.dp)
                        .offset { IntOffset((progress * limitPx).roundToInt(), 0) }
                        .size(knobSize)
                        .shadow(4.dp, CircleShape, ambientColor = Color.White.copy(alpha = 0.45f))
                        .clip(CircleShape)
                        .background(Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_call), null, tint = CallGreen, modifier = Modifier.size(11.dp))
                }
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_call_end), null, tint = CallRed, modifier = Modifier.size(8.dp))
                Spacer(Modifier.width(2.dp))
                Text("Decline", color = CallRed, fontSize = 7.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Mini grey glass slider pill with a centre knob switching red ↔ green. */
@Composable
private fun PreviewSlider() {
    val density = LocalDensity.current
    val knobSize = 30.dp
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val limit = ((maxWidth - knobSize) / 2 - 4.dp).coerceAtLeast(30.dp)
        val limitPx = with(density) { limit.toPx() }
        val transition = rememberInfiniteTransition(label = "previewSlider")
        val knob by transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "previewSliderKnob"
        )
        val accent = when {
            knob < -0.15f -> CallRed
            knob > 0.15f -> CallGreen
            else -> Color(0xFF5D5E68)
        }
        val shape = RoundedCornerShape(22.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(shape)
                .shadow(4.dp, shape, ambientColor = Color.Black.copy(alpha = 0.30f))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFFB8BAC4).copy(alpha = 0.42f),
                            Color(0xFF555660).copy(alpha = 0.66f),
                            Color(0xFF2C2D35).copy(alpha = 0.84f)
                        )
                    ),
                    shape
                )
                .liquidGlassSurface(shape, alpha = 0.12f, borderAlpha = 0.55f, borderWidth = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            val declineAlpha = ((0.72f + 0.28f * (-knob).coerceAtLeast(0f)) * (1f - 0.90f * knob.coerceAtLeast(0f))).coerceIn(0.10f, 1f)
            val answerAlpha = ((0.72f + 0.28f * knob.coerceAtLeast(0f)) * (1f - 0.90f * (-knob).coerceAtLeast(0f))).coerceIn(0.10f, 1f)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Decline", color = CallRed.copy(alpha = declineAlpha), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                Text("Answer", color = CallGreen.copy(alpha = answerAlpha), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .offset { IntOffset((knob * limitPx).roundToInt(), 0) }
                    .size(knobSize)
                    .shadow(4.dp, CircleShape, ambientColor = accent.copy(alpha = 0.55f))
                    .clip(CircleShape)
                    .liquidColorFill(accent, CircleShape, borderWidth = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(if (knob < -0.15f) R.drawable.ic_call_end else R.drawable.ic_call),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

/** Mini dark concentric glow rings with white phone button and red Decline pill. */
@Composable
private fun PreviewGlowLight() {
    val transition = rememberInfiniteTransition(label = "previewGlowRings")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "previewGlowRingPulse"
    )
    val haloScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.20f,
        animationSpec = infiniteRepeatable(animation = tween(1400), repeatMode = RepeatMode.Restart),
        label = "previewGlowHaloScale"
    )
    val haloAlpha by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(animation = tween(1400), repeatMode = RepeatMode.Restart),
        label = "previewGlowHaloAlpha"
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(50.dp)
                    .graphicsLayer {
                        scaleX = haloScale
                        scaleY = haloScale
                        alpha = haloAlpha
                    }
                    .clip(CircleShape)
                    .background(Color(0xFF050914))
            )
            Box(
                Modifier
                    .size(50.dp)
                    .graphicsLayer {
                        val s = 1f + 0.035f * pulse
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(Color(0xFF070B18).copy(alpha = 0.56f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.12f + 0.08f * pulse), CircleShape)
            )
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF090E1D).copy(alpha = 0.68f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            )
            Box(
                Modifier
                    .size(29.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0D1224).copy(alpha = 0.80f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(23.dp)
                    .shadow(4.dp, CircleShape, ambientColor = Color.White.copy(alpha = 0.45f))
                    .clip(CircleShape)
                    .background(Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_call), null, tint = CallGreen, modifier = Modifier.size(11.dp))
            }
        }
        Spacer(Modifier.height(3.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .liquidColorFill(CallRed, RoundedCornerShape(50), borderWidth = 0.8.dp)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_call_end), null, tint = Color.White, modifier = Modifier.size(8.dp))
            Spacer(Modifier.width(2.dp))
            Text("Decline", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Mini Message / Urgent? chips above the glass banner pill with Decline · answer · Answer. */
@Composable
private fun PreviewBanner() {
    val transition = rememberInfiniteTransition(label = "previewBannerPulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "previewBannerPulseValue"
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            PreviewMiniChip(iconRes = R.drawable.ic_chat, label = "Message")
            PreviewMiniChip(iconRes = R.drawable.ic_bell, label = "Urgent?")
        }
        Spacer(Modifier.height(3.dp))
        val pillShape = RoundedCornerShape(20.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(pillShape)
                .liquidGlassSurface(pillShape, alpha = 0.22f, borderAlpha = 0.60f, borderWidth = 1.dp)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(17.dp)
                        .clip(CircleShape)
                        .background(CallRed.copy(alpha = 0.22f), CircleShape)
                        .border(0.6.dp, CallRed.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_call_end), null, tint = CallRed, modifier = Modifier.size(8.dp))
                }
                Spacer(Modifier.width(3.dp))
                Text("Decline", color = CallRed, fontSize = 7.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .graphicsLayer {
                        val s = 1f + 0.04f * pulse
                        scaleX = s
                        scaleY = s
                    }
                    .shadow(4.dp, CircleShape, ambientColor = CallGreen.copy(alpha = 0.55f))
                    .clip(CircleShape)
                    .liquidColorFill(CallGreen, CircleShape, borderWidth = 0.8.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_call), null, tint = Color.White, modifier = Modifier.size(13.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Answer", color = CallGreen, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(3.dp))
                Box(
                    modifier = Modifier
                        .size(17.dp)
                        .clip(CircleShape)
                        .background(CallGreen.copy(alpha = 0.22f), CircleShape)
                        .border(0.6.dp, CallGreen.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_call), null, tint = CallGreen, modifier = Modifier.size(8.dp))
                }
            }
        }
    }
}

@Composable
private fun PreviewMiniChip(
    @DrawableRes iconRes: Int,
    label: String
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .liquidGlassSurface(RoundedCornerShape(50), alpha = 0.18f, borderAlpha = 0.55f, borderWidth = 0.8.dp)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(iconRes), null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(8.dp))
        Spacer(Modifier.width(2.dp))
        Text(label, color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Miniature Liquid Glass answer/decline pill with the same moving highlight as the call screen. */
@Composable
private fun PreviewGlassPill(
    @DrawableRes iconRes: Int,
    label: String,
    color: Color,
    shimmer: Float
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .width(68.dp)
            .height(32.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        color.copy(alpha = 0.58f),
                        color.copy(alpha = 0.44f),
                        color.copy(alpha = 0.60f)
                    )
                ),
                shape
            )
            .liquidGlassSurface(shape, alpha = 0.16f, borderAlpha = 0.65f, borderWidth = 1.dp)
            .drawWithContent {
                val w = size.width
                val centerX = shimmer * w
                val half = w * 0.30f
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.42f), Color.Transparent),
                        startX = centerX - half,
                        endX = centerX + half
                    )
                )
                drawContent()
            },
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(iconRes), null, tint = Color.White, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(3.dp))
            Text(label, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

/**
 * Live preview of the incoming call screen: caller, optional call status and the actual
 * answer controls produced by the selected answering style and call-pick gesture.
 */
@Composable
fun IncomingCallPreview(
    style: String,
    gesture: String,
    callerName: String = "Mom",
    statusEmoji: String = "",
    statusText: String = "",
    modifier: Modifier = Modifier
) {
    // Beta v2.1.30-beta.7: OEM styles draw their own miniature pickup screen while the
    // style's pickup layout is active (Match answering style).
    if (gesture == AnswerGestureResolve.STYLE_PICK_GESTURE && style in OEM_ANSWER_STYLES) {
        OemIncomingPreview(style = style, callerName = callerName, modifier = modifier)
        return
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF3949AB), Color(0xFF1A237E), Color(0xFF0D1030))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val ringTransition = rememberInfiniteTransition(label = "previewPhotoRing")
            val ringScale by ringTransition.animateFloat(
                initialValue = 1f,
                targetValue = 1.18f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "previewRingScale"
            )
            val ringAlpha by ringTransition.animateFloat(
                initialValue = 0.9f,
                targetValue = 0.55f,
                animationSpec = infiniteRepeatable(animation = tween(2200), repeatMode = RepeatMode.Reverse),
                label = "previewRingAlpha"
            )
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .graphicsLayer {
                            scaleX = ringScale
                            scaleY = ringScale
                            this.alpha = ringAlpha
                        }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.07f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        callerName.trim().take(1).uppercase().ifEmpty { "?" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                callerName,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Incoming call…",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 10.sp
            )
            val statusLabel = listOf(statusEmoji, statusText).filter { it.isNotBlank() }.joinToString(" ")
            if (statusLabel.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.28f))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        statusLabel,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            PreviewCallControls(style = style, gesture = gesture)
        }
    }
}

// ---- appearance / theme preview -------------------------------------------

@Composable
fun ThemeLivePreview(modifier: Modifier = Modifier) {
    val accent = LocalAccentColor.current
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(scheme.background)
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_call),
                    contentDescription = null,
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(12.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                "OpenDial",
                color = scheme.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(scheme.primaryContainer)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(scheme.surface)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.20f))
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Mom", color = scheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Text("Mobile · 2 min ago", color = scheme.onSurfaceVariant, fontSize = 9.sp)
            }
            Box(
                Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(CallGreen)
            )
        }
        Spacer(Modifier.height(5.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(scheme.surfaceVariant)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(scheme.primaryContainer)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Accent colour",
                color = scheme.onSurfaceVariant,
                fontSize = 10.sp,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    "Call",
                    color = scheme.onPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ---- app icon preview -----------------------------------------------------

@Composable
fun AppIconLivePreview(iconId: String, label: String, modifier: Modifier = Modifier) {
    val colors = IconPreviewColors[iconId] ?: IconPreviewColors["default"]!!
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF2B3550), Color(0xFF151A2B)))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(colors)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(IconGlyphRes[iconId] ?: R.drawable.ic_icon_glyph_default),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(46.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "OpenDial · $label",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ---- call status preview --------------------------------------------------

@Composable
fun CallStatusLivePreview(emoji: String, text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF3949AB), Color(0xFF1A237E)))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Text("M", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Mom · Incoming call",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            val label = listOf(emoji, text).filter { it.isNotBlank() }.joinToString(" ")
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.28f))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    label.ifBlank { "Your status appears here" },
                    color = if (label.isBlank()) Color.White.copy(alpha = 0.60f) else Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ---- profile / group previews ---------------------------------------------

@Composable
private fun PreviewChip(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
fun ProfileLivePreview(
    name: String,
    daysMask: Int,
    startHour: Int,
    endHour: Int,
    action: String,
    vibrate: Boolean,
    modifier: Modifier = Modifier
) {
    val window = when {
        startHour == endHour -> "All day · from ${PhoneUtils.hourLabel(startHour)}"
        startHour > endHour -> "${PhoneUtils.hourLabel(startHour)} – ${PhoneUtils.hourLabel(endHour)} next day"
        else -> "${PhoneUtils.hourLabel(startHour)} – ${PhoneUtils.hourLabel(endHour)}"
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_schedule),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    name.trim().ifEmpty { "Profile" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    window,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PreviewChip(PhoneUtils.daysSummary(daysMask), Modifier.weight(1f, fill = false))
            if (vibrate) PreviewChip("Vibrate")
        }
        Spacer(Modifier.height(6.dp))
        val reject = action != "none"
        Text(
            profileActionLabel(action),
            style = MaterialTheme.typography.labelMedium,
            color = if (reject) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GroupLivePreview(
    name: String,
    members: List<Pair<String, String>>,
    backgroundLabel: String,
    ringtoneLabel: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_groups),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    name.trim().ifEmpty { "Group" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${members.size} member" + if (members.size == 1) "" else "s",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (members.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                members.take(5).forEach { (memberName, memberNumber) ->
                    ContactAvatar(memberName.ifBlank { memberNumber }, memberNumber, -1L, 28.dp)
                }
                if (members.size > 5) {
                    Text(
                        "+${members.size - 5}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PreviewChip("Background: $backgroundLabel", Modifier.weight(1f, fill = false))
            PreviewChip("Ringtone: $ringtoneLabel", Modifier.weight(1f, fill = false))
        }
    }
}

// ---- auto redial / after-call / speed dial previews -----------------------

@Composable
fun AutoRedialLivePreview(
    enabled: Boolean,
    intervalMs: Int,
    maxCount: Int,
    modifier: Modifier = Modifier
) {
    val intervalLabel = when (intervalMs) {
        1000 -> "1 second"
        2000 -> "2 seconds"
        5000 -> "5 seconds"
        else -> "${intervalMs / 1000} seconds"
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_redial),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Auto redial",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    if (enabled) "Busy · redialing in $intervalLabel" else "Auto redial is off",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (enabled) {
                    Text(
                        "Attempt 1 of $maxCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (enabled) {
                Text(
                    "Cancel",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun AfterCallLivePreview(
    voicemail: String,
    summaryEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val accent = if (summaryEnabled) MaterialTheme.colorScheme.primary else CallGreen
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(if (summaryEnabled) R.drawable.ic_history else R.drawable.ic_check_circle),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (summaryEnabled) "Call-ended summary is ON" else "Call screen closes after a call",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (summaryEnabled) "Duration · recording status · Call back / Note / Done"
                    else "You go straight back to Home when the call ends",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (summaryEnabled) {
            Spacer(Modifier.height(5.dp))
            Row(
                modifier = Modifier.padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    Triple(R.drawable.ic_call, "Call back", CallGreen),
                    Triple(R.drawable.ic_notes, "Add note", CallGreen),
                    Triple(R.drawable.ic_check, "Done", MaterialTheme.colorScheme.primary)
                ).forEach { (icon, label, tint) ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(tint.copy(alpha = 0.12f))
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painterResource(icon),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(9.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            label,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Medium,
                            color = tint
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                }
            }
            Spacer(Modifier.height(5.dp))
        } else {
            Spacer(Modifier.height(6.dp))
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "1",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                "Long-press 1 · Voicemail: ${voicemail.ifBlank { "Not set" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SpeedDialLivePreview(
    speedDial: Map<Int, Favourite>,
    highlightKey: Int?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowKeys.forEach { key ->
                    val fav = speedDial[key]
                    val isHighlight = highlightKey == key
                    val label = when {
                        key == 1 -> "Voicemail"
                        fav != null -> fav.name
                        else -> "—"
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isHighlight) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface
                            )
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            key.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (key == 1 || fav != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
