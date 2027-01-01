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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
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
import com.danish.opendial.ui.theme.LocalUiStyle
import com.danish.opendial.ui.theme.PickupAnswerDeep
import com.danish.opendial.ui.theme.PickupAnswerGreen
import com.danish.opendial.ui.theme.PickupAnswerLight
import com.danish.opendial.ui.theme.PickupDeclineDeep
import com.danish.opendial.ui.theme.PickupDeclineLight
import com.danish.opendial.ui.theme.PickupDeclineRed
import com.danish.opendial.util.AnswerGestureResolve
import com.danish.opendial.util.PhoneUtils

/**
 * Shared "live preview" card used by every customization screen. The [label] sits above a
 * portrait phone-shaped frame. Since v2.1.30-beta.9 previews render at a real phone layout
 * (360 x 760 dp) inside the frame and are scaled down as a whole, instead of a squashed
 * landscape sample card.
 */
@Composable
fun LivePreviewCard(
    label: String,
    modifier: Modifier = Modifier,
    frameWidth: Dp = 204.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, bottom = 6.dp)
        )
        PhonePreviewStage(frameWidth = frameWidth, content = content)
    }
}

private val PHONE_LOGICAL_WIDTH = 360.dp
private val PHONE_LOGICAL_HEIGHT = 760.dp

/** Portrait phone mockup: lays out [content] on a 360 x 760 dp screen and scales it into [frameWidth]. */
@Composable
private fun PhonePreviewStage(
    frameWidth: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val phoneShape = RoundedCornerShape(32.dp)
    val frameHeight = frameWidth * (760f / 360f)
    val scale = frameWidth / PHONE_LOGICAL_WIDTH
    Box(
        modifier = modifier
            .width(frameWidth)
            .height(frameHeight)
            .shadow(
                elevation = 14.dp,
                shape = phoneShape,
                ambientColor = Color.Black.copy(alpha = 0.32f),
                spotColor = Color.Black.copy(alpha = 0.40f)
            )
            .clip(phoneShape)
            .background(Color.Black)
    ) {
        // Beta v2.1.30-beta.11: measure the preview content at the full 360 x 760 dp phone
        // size, place it at the frame origin and scale the whole layer down to fit.
        // Important Compose detail found on device in beta.10: a layout modifier that
        // REPORTS a size larger than its incoming constraints (360 x 760 dp inside the
        // 204 dp frame) is coerced by Compose and its overflowing content is centred inside
        // the coerced bounds, shifting the preview by (-78, -165) dp so only a clipped corner
        // shows. Reporting the constrained frame size instead (and placing the 360 x 760 dp
        // content at (0, 0) ourselves) avoids that centring completely. The outer
        // graphicsLayer owns the scale from the top-left corner; the outer frame clip crops
        // anything outside the phone mockup.
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0f)
                }
                .layout { measurable, constraints ->
                    val logicalWidth = PHONE_LOGICAL_WIDTH.roundToPx()
                    val logicalHeight = PHONE_LOGICAL_HEIGHT.roundToPx()
                    val placeable = measurable.measure(Constraints.fixed(logicalWidth, logicalHeight))
                    val stageWidth = logicalWidth.coerceIn(constraints.minWidth, constraints.maxWidth)
                    val stageHeight = logicalHeight.coerceIn(constraints.minHeight, constraints.maxHeight)
                    layout(stageWidth, stageHeight) { placeable.place(0, 0) }
                },
            content = content
        )
        // Bezel overlay above the scaled screen.
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(4.dp, Color(0xFF14161A), phoneShape)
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
                    elevation = 8.dp,
                    shape = CircleShape,
                    ambientColor = bg.copy(alpha = 0.50f),
                    spotColor = bg.copy(alpha = 0.65f)
                )
                .clip(CircleShape)
                .liquidColorFill(bg, CircleShape, borderWidth = 1.5.dp)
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
            Spacer(Modifier.height(8.dp))
            Text(
                label,
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 14.sp,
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
                elevation = (if (compact) 2.dp else 3.dp) + 3.dp * e,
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
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.78f),
                        color.copy(alpha = 0.50f + 0.35f * e),
                        Color.White.copy(alpha = 0.22f)
                    )
                ),
                shape = shape
            )
            .padding(horizontal = if (compact) 10.dp else 13.dp, vertical = if (compact) 5.dp else 7.dp)
    ) {
        if (!compact) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(lerp(color, Color.White, 0.60f))
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = Color.White,
            fontSize = if (compact) 11.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/**
 * Open gesture stage matching the real beta.6 pickup control, sized for the portrait phone
 * preview: floating glass chips that fade as the knob travels, radial glow and a glossy
 * colour-shifting orb (green for answer, red while heading to decline).
 */
@Composable
private fun PreviewSwipeStage(gesture: String) {
    val density = LocalDensity.current
    val isHorizontal = gesture == "swipe_right" || gesture == "swipe_left"
    val isAny = gesture == "swipe_any"
    val isUpOnly = gesture == "swipe_up_only"
    val stageHeight = when {
        isHorizontal -> 132.dp
        isAny -> 202.dp
        isUpOnly -> 188.dp
        else -> 192.dp
    }
    val travelX = with(density) { (if (isHorizontal) 30.dp else 34.dp).toPx() }
    val travelY = with(density) { 18.dp.toPx() }
    val hintFade = with(density) { 14.dp.toPx() }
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
                    .size(230.dp)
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
                        Modifier.align(Alignment.CenterStart).padding(start = 4.dp),
                        compact = true,
                        emphasis = startEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintLine(
                        "Answer  →",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
                        compact = true,
                        emphasis = endEmphasis,
                        alpha = hintAlpha
                    )
                }
                "swipe_left" -> {
                    GestureHintLine(
                        "←  Answer",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.CenterStart).padding(start = 4.dp),
                        compact = true,
                        emphasis = startEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintLine(
                        "Decline  →",
                        PickupDeclineRed,
                        Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
                        compact = true,
                        emphasis = endEmphasis,
                        alpha = hintAlpha
                    )
                }
                "swipe_any" -> {
                    GestureHintLine(
                        "↑  Answer",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.TopCenter).padding(top = 4.dp),
                        emphasis = topEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintLine(
                        "↓  Decline",
                        PickupDeclineRed,
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
                        emphasis = bottomEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintLine(
                        "←  Decline",
                        PickupDeclineRed,
                        Modifier.align(Alignment.CenterStart).padding(start = 4.dp),
                        compact = true,
                        emphasis = startEmphasis,
                        alpha = hintAlpha
                    )
                    GestureHintLine(
                        "Answer  →",
                        PickupAnswerGreen,
                        Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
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
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(knobMain.copy(alpha = 0.13f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                )
                Box(
                    Modifier
                        .size(64.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(knobMain.copy(alpha = pulseAlpha))
                )
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .shadow(
                            elevation = 10.dp,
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
                            width = 1.5.dp,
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
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
        if (isUpOnly) {
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .height(44.dp)
                    .widthIn(min = 116.dp)
                    .shadow(
                        elevation = 4.dp,
                        shape = RoundedCornerShape(50),
                        ambientColor = PickupDeclineRed.copy(alpha = 0.55f),
                        spotColor = PickupDeclineDeep.copy(alpha = 0.65f)
                    )
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(listOf(PickupDeclineLight, PickupDeclineRed, PickupDeclineDeep)),
                        RoundedCornerShape(50)
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.50f), RoundedCornerShape(50))
                    .padding(horizontal = 18.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_call_end),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text("Decline", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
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
                    .size(96.dp)
                    .graphicsLayer {
                        scaleX = haloScale
                        scaleY = haloScale
                    }
                    .clip(CircleShape)
                    .background(color.copy(alpha = haloAlpha))
            )
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = color.copy(alpha = 0.50f),
                        spotColor = color.copy(alpha = 0.65f)
                    )
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.24f), CircleShape)
                    .background(Color.White.copy(alpha = 0.08f), CircleShape)
                    .border(
                        width = 1.5.dp,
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
                Icon(painterResource(iconRes), null, tint = color, modifier = Modifier.size(28.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(label, color = Color.White.copy(alpha = 0.90f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/** Incoming-call controls matching the real in-call screen for the chosen style and gesture. */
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
            PreviewCircle(R.drawable.ic_call_end, CallRed, 52.dp, 23.dp)
            PreviewCircle(R.drawable.ic_call, CallGreen, 52.dp, 23.dp)
        }
        "fullscreen" -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PreviewCircle(R.drawable.ic_call_end, CallRed, 68.dp, 29.dp, "Decline")
            PreviewCircle(R.drawable.ic_call, CallGreen, 68.dp, 29.dp, "Answer")
        }
        else -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PreviewCircle(R.drawable.ic_call_end, CallRed, 62.dp, 26.dp, "Decline")
            PreviewCircle(R.drawable.ic_call, CallGreen, 62.dp, 26.dp, "Answer")
        }
    }
}

/** Glass "slide to answer" bar with a white knob and green phone icon. */
@Composable
private fun PreviewGlideAnswer() {
    val density = LocalDensity.current
    val knobSize = 46.dp
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val limit = (maxWidth - knobSize - 20.dp).coerceAtLeast(40.dp)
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
        val shape = RoundedCornerShape(30.dp)
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(shape)
                    .liquidGlassSurface(shape, alpha = 0.16f, borderAlpha = 0.55f, borderWidth = 1.5.dp)
                    .background(
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.04f))),
                        shape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "slide to answer",
                    color = Color.White.copy(alpha = (0.82f - 0.56f * progress).coerceAtLeast(0.24f)),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 28.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 9.dp)
                        .offset { IntOffset((progress * limitPx).roundToInt(), 0) }
                        .size(knobSize)
                        .shadow(5.dp, CircleShape, ambientColor = Color.White.copy(alpha = 0.45f))
                        .clip(CircleShape)
                        .background(Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_call), null, tint = CallGreen, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_call_end), null, tint = CallRed, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Decline", color = CallRed, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Grey glass slider pill with a centre knob switching red ↔ green. */
@Composable
private fun PreviewSlider() {
    val density = LocalDensity.current
    val knobSize = 54.dp
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val limit = ((maxWidth - knobSize) / 2 - 8.dp).coerceAtLeast(30.dp)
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
        val shape = RoundedCornerShape(38.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .clip(shape)
                .shadow(6.dp, shape, ambientColor = Color.Black.copy(alpha = 0.30f))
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
                .liquidGlassSurface(shape, alpha = 0.12f, borderAlpha = 0.55f, borderWidth = 1.5.dp),
            contentAlignment = Alignment.Center
        ) {
            val declineAlpha = ((0.72f + 0.28f * (-knob).coerceAtLeast(0f)) * (1f - 0.90f * knob.coerceAtLeast(0f))).coerceIn(0.10f, 1f)
            val answerAlpha = ((0.72f + 0.28f * knob.coerceAtLeast(0f)) * (1f - 0.90f * (-knob).coerceAtLeast(0f))).coerceIn(0.10f, 1f)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Decline", color = CallRed.copy(alpha = declineAlpha), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Answer", color = CallGreen.copy(alpha = answerAlpha), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .offset { IntOffset((knob * limitPx).roundToInt(), 0) }
                    .size(knobSize)
                    .shadow(5.dp, CircleShape, ambientColor = accent.copy(alpha = 0.55f))
                    .clip(CircleShape)
                    .liquidColorFill(accent, CircleShape, borderWidth = 1.5.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(if (knob < -0.15f) R.drawable.ic_call_end else R.drawable.ic_call),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/** Dark concentric glow rings with white phone button and red Decline pill. */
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
        Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(88.dp)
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
                    .size(88.dp)
                    .graphicsLayer {
                        val s = 1f + 0.035f * pulse
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(Color(0xFF070B18).copy(alpha = 0.56f))
                    .border(1.2.dp, Color.White.copy(alpha = 0.12f + 0.08f * pulse), CircleShape)
            )
            Box(
                Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF090E1D).copy(alpha = 0.68f))
                    .border(1.2.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            )
            Box(
                Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0D1224).copy(alpha = 0.80f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .shadow(5.dp, CircleShape, ambientColor = Color.White.copy(alpha = 0.45f))
                    .clip(CircleShape)
                    .background(Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_call), null, tint = CallGreen, modifier = Modifier.size(21.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .liquidColorFill(CallRed, RoundedCornerShape(50), borderWidth = 1.2.dp)
                .padding(horizontal = 18.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_call_end), null, tint = Color.White, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(7.dp))
            Text("Decline", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Message / Urgent? chips above the glass banner pill with Decline · answer · Answer. */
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PreviewMiniChip(iconRes = R.drawable.ic_chat, label = "Message")
            PreviewMiniChip(iconRes = R.drawable.ic_bell, label = "Urgent?")
        }
        Spacer(Modifier.height(12.dp))
        val pillShape = RoundedCornerShape(36.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(pillShape)
                .liquidGlassSurface(pillShape, alpha = 0.22f, borderAlpha = 0.60f, borderWidth = 1.5.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(CallRed.copy(alpha = 0.22f), CircleShape)
                        .border(1.dp, CallRed.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_call_end), null, tint = CallRed, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text("Decline", color = CallRed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .graphicsLayer {
                        val s = 1f + 0.04f * pulse
                        scaleX = s
                        scaleY = s
                    }
                    .shadow(5.dp, CircleShape, ambientColor = CallGreen.copy(alpha = 0.55f))
                    .clip(CircleShape)
                    .liquidColorFill(CallGreen, CircleShape, borderWidth = 1.2.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_call), null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Answer", color = CallGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(CallGreen.copy(alpha = 0.22f), CircleShape)
                        .border(1.dp, CallGreen.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_call), null, tint = CallGreen, modifier = Modifier.size(16.dp))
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
            .liquidGlassSurface(RoundedCornerShape(50), alpha = 0.18f, borderAlpha = 0.55f, borderWidth = 1.2.dp)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(iconRes), null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Liquid Glass answer/decline pill with the same moving highlight as the call screen. */
@Composable
private fun PreviewGlassPill(
    @DrawableRes iconRes: Int,
    label: String,
    color: Color,
    shimmer: Float
) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .width(122.dp)
            .height(56.dp)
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
            .liquidGlassSurface(shape, alpha = 0.16f, borderAlpha = 0.65f, borderWidth = 1.5.dp)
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
            Icon(painterResource(iconRes), null, tint = Color.White, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(7.dp))
            Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

/**
 * Live preview of the incoming call screen laid out for a real 360 x 760 dp phone: caller,
 * optional call status and the actual answer controls produced by the selected answering
 * style and call-pick gesture. OEM styles render their real full-screen pickup layout.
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
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val ringTransition = rememberInfiniteTransition(label = "previewPhotoRing")
            val ringScale by ringTransition.animateFloat(
                initialValue = 1f,
                targetValue = 1.12f,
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
            Spacer(Modifier.height(28.dp))
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .graphicsLayer {
                            scaleX = ringScale
                            scaleY = ringScale
                            this.alpha = ringAlpha
                        }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.07f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF5C6BC0), Color(0xFF303F9F)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        callerName.trim().take(1).uppercase().ifEmpty { "?" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 42.sp
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                callerName,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 28.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "Incoming call…",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 15.sp
            )
            val statusLabel = listOf(statusEmoji, statusText).filter { it.isNotBlank() }.joinToString(" ")
            if (statusLabel.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color.Black.copy(alpha = 0.28f))
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        statusLabel,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            PreviewCallControls(style = style, gesture = gesture)
            Spacer(Modifier.height(8.dp))
        }
    }
}

// ---- appearance / theme preview -------------------------------------------

@Composable
fun ThemeLivePreview(modifier: Modifier = Modifier) {
    val accent = LocalAccentColor.current
    val scheme = MaterialTheme.colorScheme
    val uiStyle = LocalUiStyle.current
    val dark = scheme.background.red * 0.299f + scheme.background.green * 0.587f + scheme.background.blue * 0.114f < 0.5f
    val rowCorner = RoundedCornerShape(uiStyle.cardCorner)
    val rowPadV = uiStyle.rowVerticalPadding
    val rowAvatar = uiStyle.avatarSize
    val fontMul = uiStyle.fontMultiplier

    val previewItems = listOf(
        Triple("M", "Mom", "Incoming · 1:42 · 4:15 pm"),
        Triple("R", "Rahul (2)", "Missed · 4:01 pm"),
        Triple("A", "Arjun", "Outgoing · No answer · 3:12 pm")
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(scheme.background)
            .padding(top = 24.dp, bottom = if (uiStyle.floatingNav) 18.dp else 0.dp)
    ) {
        // Search pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(50))
                .background(scheme.surfaceContainerHigh)
                .border(1.dp, scheme.outlineVariant.copy(alpha = 0.55f), RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                "Search name or number",
                color = scheme.onSurfaceVariant,
                fontSize = (14f * fontMul).sp,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(14.dp))
        // Filter chips preview
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(scheme.primaryContainer)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    "All",
                    color = scheme.onPrimaryContainer,
                    fontSize = (12f * fontMul).sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(scheme.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    "Missed (1)",
                    color = if (dark) Color(0xFFF28B82) else scheme.error,
                    fontSize = (12f * fontMul).sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        // List rows preview reflecting density / card style / corners / font scale
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (uiStyle.isHairline) 0.dp else uiStyle.cardGap)
        ) {
            previewItems.forEachIndexed { idx, (initial, name, sub) ->
                val isMissed = idx == 1
                val avatarColors = listOf(Color(0xFF2563EB), Color(0xFFEA580C), Color(0xFF16A34A))
                val itemMod = when {
                    uiStyle.isHairline -> Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = rowPadV)
                    uiStyle.isGlass -> Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(rowCorner)
                        .background(
                            scheme.surfaceContainerHigh.copy(alpha = if (dark) 0.58f else 0.78f),
                            rowCorner
                        )
                        .liquidGlassSurface(
                            shape = rowCorner,
                            alpha = if (dark) 0.08f else 0.14f,
                            borderAlpha = if (dark) 0.28f else 0.65f,
                            borderWidth = 1.dp
                        )
                        .padding(horizontal = 12.dp, vertical = rowPadV)
                    else -> Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(rowCorner)
                        .background(scheme.surfaceContainerLow, rowCorner)
                        .border(
                            1.dp,
                            scheme.outlineVariant.copy(alpha = if (dark) 0.35f else 0.55f),
                            rowCorner
                        )
                        .padding(horizontal = 12.dp, vertical = rowPadV)
                }
                Column {
                    Row(
                        modifier = itemMod,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(rowAvatar)
                                .clip(CircleShape)
                                .background(avatarColors[idx]),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                initial,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = (16f * fontMul).sp
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                name,
                                color = if (isMissed) (if (dark) Color(0xFFF28B82) else scheme.error) else scheme.onSurface,
                                fontSize = (15f * fontMul).sp,
                                fontWeight = if (isMissed) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                sub,
                                color = when (idx) {
                                    1 -> if (dark) Color(0xFFF28B82) else Color(0xFFD93025)
                                    2 -> if (dark) Color(0xFF60A5FA) else Color(0xFF1A73E8)
                                    else -> if (dark) Color(0xFF4ADE80) else Color(0xFF188038)
                                },
                                fontSize = (12f * fontMul).sp,
                                maxLines = 1
                            )
                        }
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(CallGreen.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_call),
                                contentDescription = null,
                                tint = CallGreen,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (uiStyle.isHairline) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 68.dp, end = 16.dp)
                                .height(1.dp)
                                .background(scheme.outlineVariant.copy(alpha = 0.55f))
                        )
                    }
                }
            }
        }
        // Bottom nav bar preview
        val navTabs = listOf(
            R.drawable.ic_star to "Favs",
            R.drawable.ic_history to "Recents",
            R.drawable.ic_contacts to "Contacts"
        )
        if (uiStyle.floatingNav) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .shadow(8.dp, RoundedCornerShape(28.dp))
                    .clip(RoundedCornerShape(28.dp))
                    .background(scheme.surfaceContainerHigh)
                    .border(
                        1.dp,
                        if (dark) Color.White.copy(alpha = 0.12f) else scheme.outlineVariant,
                        RoundedCornerShape(28.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                navTabs.forEachIndexed { idx, (icon, label) ->
                    val active = idx == 1
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (active) scheme.primaryContainer else Color.Transparent)
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            painterResource(icon),
                            contentDescription = null,
                            tint = if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            label,
                            color = if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scheme.surface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                navTabs.forEachIndexed { idx, (icon, label) ->
                    val active = idx == 1
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) scheme.primaryContainer else Color.Transparent)
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                painterResource(icon),
                                contentDescription = null,
                                tint = if (active) accent else scheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            label,
                            color = if (active) accent else scheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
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
                    .size(120.dp)
                    .clip(RoundedCornerShape(34.dp))
                    .background(Brush.linearGradient(colors)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(IconGlyphRes[iconId] ?: R.drawable.ic_icon_glyph_default),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(86.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "OpenDial · $label",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Home screen icon",
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 13.sp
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(64.dp))
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Text("M", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 42.sp)
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "Mom",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Incoming call…",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 15.sp
            )
            Spacer(Modifier.height(16.dp))
            val label = listOf(emoji, text).filter { it.isNotBlank() }.joinToString(" ")
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.Black.copy(alpha = 0.28f))
                    .padding(horizontal = 20.dp, vertical = 11.dp)
            ) {
                Text(
                    label.ifBlank { "Your status appears here" },
                    color = if (label.isBlank()) Color.White.copy(alpha = 0.60f) else Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 3,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(CallRed),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_call_end),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(CallGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_call),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

// ---- profile / group previews ---------------------------------------------

@Composable
private fun PreviewChip(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 7.dp)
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
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_schedule),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    name.trim().ifEmpty { "Profile" },
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    window,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PreviewChip(PhoneUtils.daysSummary(daysMask), Modifier.weight(1f, fill = false))
            if (vibrate) PreviewChip("Vibrate")
        }
        Spacer(Modifier.height(14.dp))
        val reject = action != "none"
        Text(
            profileActionLabel(action),
            color = if (reject) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 15.sp,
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
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_groups),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    name.trim().ifEmpty { "Group" },
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${members.size} member" + if (members.size == 1) "" else "s",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp
                )
            }
        }
        if (members.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                members.take(5).forEach { (memberName, memberNumber) ->
                    ContactAvatar(memberName.ifBlank { memberNumber }, memberNumber, -1L, 44.dp)
                }
                if (members.size > 5) {
                    Text(
                        "+${members.size - 5}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_redial),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Auto redial",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (enabled) "Busy · redialing in $intervalLabel" else "Auto redial is off",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp
                )
                if (enabled) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Attempt 1 of $maxCount",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
            }
            if (enabled) {
                Spacer(Modifier.width(8.dp))
                Text(
                    "Cancel",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 16.sp,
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
            .padding(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val accent = if (summaryEnabled) MaterialTheme.colorScheme.primary else CallGreen
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(if (summaryEnabled) R.drawable.ic_history else R.drawable.ic_check_circle),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (summaryEnabled) "Call-ended summary is ON" else "Call screen closes after a call",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (summaryEnabled) "Duration · recording status · Call back / Note / Done"
                    else "You go straight back to Home when the call ends",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (summaryEnabled) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painterResource(icon),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = tint
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        } else {
            Spacer(Modifier.height(14.dp))
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "1",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                "Long-press 1 · Voicemail: ${voicemail.ifBlank { "Not set" }}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                maxLines = 2,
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
            .padding(horizontal = 20.dp, vertical = 30.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "Speed dial",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Long-press a key 2–9 to assign",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(20.dp))
        listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                            .height(118.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                if (isHighlight) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface
                            )
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            key.toString(),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            label,
                            color = if (key == 1 || fav != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
