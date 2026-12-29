package com.danish.opendial.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.R
import com.danish.opendial.data.ContactsRepository
import com.danish.opendial.ui.theme.CallGreen
import com.danish.opendial.ui.theme.CallRed
import com.danish.opendial.util.PhoneUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Beta v2.1.30-beta.7: clean-room OEM-inspired incoming-call pickup screens.
 *
 * These are original Compose recreations of the general look of four phone-app pickup
 * styles (Google Dialer Material 3 Expressive, iPhone lock screen, Infinix XOS 16
 * "Glow Space", Nothing OS concept). They use no proprietary assets, fonts, sounds or
 * code from those vendors. Shown only while ringing when Call pick gesture is set to
 * "Match answering style"; an explicit Call pick gesture override keeps the generic
 * swipe/button layout.
 */
internal val OEM_ANSWER_STYLES = setOf("google", "iphone", "infinix", "nothing")

@Composable
internal fun OemIncomingScreen(
    style: String,
    callerName: String?,
    number: String,
    simLabel: String?,
    contactId: Long,
    showRemindMe: Boolean,
    silencedFeedback: Boolean,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onRemindMe: () -> Unit,
    onMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = callerName?.takeIf { it.isNotBlank() } ?: number
    when (style) {
        "google" -> GoogleIncomingScreen(
            title = title,
            number = number,
            simLabel = simLabel,
            contactId = contactId,
            silencedFeedback = silencedFeedback,
            onAnswer = onAnswer,
            onDecline = onDecline,
            onMessage = onMessage,
            modifier = modifier
        )
        "iphone" -> IphoneIncomingScreen(
            title = title,
            number = number,
            simLabel = simLabel,
            contactId = contactId,
            showRemindMe = showRemindMe,
            silencedFeedback = silencedFeedback,
            onAnswer = onAnswer,
            onDecline = onDecline,
            onRemindMe = onRemindMe,
            onMessage = onMessage,
            modifier = modifier
        )
        "infinix" -> InfinixIncomingScreen(
            title = title,
            number = number,
            simLabel = simLabel,
            contactId = contactId,
            silencedFeedback = silencedFeedback,
            onAnswer = onAnswer,
            onDecline = onDecline,
            modifier = modifier
        )
        "nothing" -> NothingIncomingScreen(
            title = title,
            number = number,
            simLabel = simLabel,
            contactId = contactId,
            silencedFeedback = silencedFeedback,
            onAnswer = onAnswer,
            onDecline = onDecline,
            modifier = modifier
        )
    }
}

// ---- shared helpers -------------------------------------------------------

@Composable
private fun rememberOemAvatar(contactId: Long): ImageBitmap? {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(
        initialValue = if (contactId > 0) ContactsRepository.peekAvatar(contactId) else null,
        contactId
    ) {
        value = if (contactId > 0) {
            withContext(Dispatchers.IO) {
                try {
                    ContactsRepository.loadAvatar(context, contactId)
                } catch (_: Exception) {
                    null
                }
            }
        } else {
            null
        }
    }
    return image
}

@Composable
private fun OemCallerAvatar(
    name: String?,
    number: String,
    contactId: Long,
    size: Dp,
    fallbackBrush: Brush,
    fallbackTextColor: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    grayscale: Boolean = false
) {
    val image = rememberOemAvatar(contactId)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(fallbackBrush, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = if (grayscale) {
                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                } else {
                    null
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = PhoneUtils.initials(name, number),
                color = fallbackTextColor,
                fontSize = fontSize,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun OemSilencedPill(onLightBackground: Boolean) {
    val background = if (onLightBackground) Color.Black.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.16f)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(R.drawable.ic_volume_off),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(13.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text("Silenced", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun rememberPressScale(
    interaction: MutableInteractionSource,
    label: String
): Pair<Boolean, Float> {
    val pressed by interaction.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(pressed) {
        if (pressed) {
            try {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } catch (_: Exception) {
            }
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = label
    )
    return pressed to scale
}

// ---- 1. Google Dialer (Material 3 Expressive) ------------------------------

@Composable
private fun GoogleIncomingScreen(
    title: String,
    number: String,
    simLabel: String?,
    contactId: Long,
    silencedFeedback: Boolean,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showNumber = title != number
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFF6F4EA), Color(0xFFF3F0E5), Color(0xFFEFECE0))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(34.dp))
            Text(
                text = title,
                color = Color(0xFF1B1C17),
                fontSize = 33.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!simLabel.isNullOrBlank() || showNumber) {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (!simLabel.isNullOrBlank()) {
                        Text(
                            text = simLabel,
                            color = Color(0xFF45473F),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                    if (!simLabel.isNullOrBlank() && showNumber) {
                        Spacer(Modifier.width(10.dp))
                    }
                    if (showNumber) {
                        Text(
                            text = number,
                            color = Color(0xFF5A5C52),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (silencedFeedback) {
                Spacer(Modifier.height(10.dp))
                OemSilencedPill(onLightBackground = true)
            }
            Spacer(Modifier.weight(0.95f))
            // Reference layout: green ring around the caller photo with a thin cream gap.
            Box(
                modifier = Modifier
                    .size(152.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = Color(0x2234A853),
                        spotColor = Color(0x2634A853)
                    )
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF63D46B), Color(0xFF2DB44B), Color(0xFF1F9D45))
                        ),
                        CircleShape
                    )
                    .padding(9.dp)
                    .background(Color(0xFFF4F2E8), CircleShape)
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                OemCallerAvatar(
                    name = title,
                    number = number,
                    contactId = contactId,
                    size = 128.dp,
                    fallbackBrush = Brush.verticalGradient(listOf(Color(0xFF7BC67B), Color(0xFF3D9A50))),
                    fallbackTextColor = Color.White,
                    fontSize = 44.sp
                )
            }
            Spacer(Modifier.weight(1.22f))
            val messageShape = RoundedCornerShape(10.dp)
            Row(
                modifier = Modifier
                    .clip(messageShape)
                    .border(1.1.dp, Color(0xFF8E9086).copy(alpha = 0.90f), messageShape)
                    .clickable(onClick = onMessage)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painterResource(R.drawable.ic_chat),
                    contentDescription = null,
                    tint = Color(0xFF23241E),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Message",
                    color = Color(0xFF23241E),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(22.dp))
            GoogleSliderBar(
                onAnswer = onAnswer,
                onDecline = onDecline,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
            )
            Spacer(Modifier.height(26.dp))
        }
    }
}

/** Material 3 Expressive bottom bar: Decline | white phone knob | Answer, drag the knob left/right. */
@Composable
private fun GoogleSliderBar(
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val knobWidth = 100.dp
    val knobHeight = 64.dp
    val barHeight = 80.dp
    val knobShape = RoundedCornerShape(knobHeight / 2)
    BoxWithConstraints(
        modifier = modifier.height(barHeight),
        contentAlignment = Alignment.Center
    ) {
        val travel = ((maxWidth - knobWidth) / 2 - 6.dp).coerceAtLeast(48.dp)
        val travelPx = with(density) { travel.toPx() }
        val thresholdPx = travelPx * 0.62f
        val offset = remember(travelPx) { Animatable(0f) }
        var handled by remember(travelPx) { mutableStateOf(false) }
        var dragging by remember(travelPx) { mutableStateOf(false) }
        val value = offset.value
        val progress = (value / thresholdPx).coerceIn(-1f, 1f)
        val positive = progress.coerceAtLeast(0f)
        val negative = (-progress).coerceAtLeast(0f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(RoundedCornerShape(barHeight / 2))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFFE7E3D4), Color(0xFFDDD9C8)))
                )
        ) {
            Text(
                text = "Decline",
                color = Color(0xFF1F201B),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 24.dp)
                    .clickable(onClick = onDecline)
            )
            Text(
                text = "Answer",
                color = Color(0xFF1F201B),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 26.dp)
                    .clickable(onClick = onAnswer)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset { IntOffset(value.roundToInt(), 0) }
                    .width(knobWidth)
                    .height(knobHeight)
                    .graphicsLayer {
                        val s = if (dragging) 1.03f else 1f
                        scaleX = s
                        scaleY = s
                    }
                    .shadow(
                        elevation = 6.dp,
                        shape = knobShape,
                        ambientColor = Color.Black.copy(alpha = 0.18f),
                        spotColor = Color.Black.copy(alpha = 0.24f)
                    )
                    .clip(knobShape)
                    .background(
                        lerp(
                            Color.White,
                            if (value >= 0f) Color(0xFFDDF3E1) else Color(0xFFF9DFDA),
                            maxOf(positive, negative) * 0.9f
                        ),
                        knobShape
                    )
                    .pointerInput(travelPx, thresholdPx) {
                        var lastZone = 0
                        fun tick() {
                            try {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } catch (_: Exception) {
                            }
                        }
                        detectHorizontalDragGestures(
                            onDragStart = {
                                handled = false
                                dragging = true
                                lastZone = 0
                            },
                            onDragCancel = {
                                dragging = false
                                lastZone = 0
                                scope.launch { offset.animateTo(0f, tween(260, easing = FastOutSlowInEasing)) }
                            },
                            onDragEnd = {
                                dragging = false
                                if (handled) return@detectHorizontalDragGestures
                                val x = offset.value
                                val decision = when {
                                    x >= thresholdPx -> "answer"
                                    x <= -thresholdPx -> "decline"
                                    else -> null
                                }
                                if (decision == null) {
                                    lastZone = 0
                                    scope.launch { offset.animateTo(0f, tween(260, easing = FastOutSlowInEasing)) }
                                } else {
                                    tick()
                                    lastZone = 0
                                    scope.launch {
                                        handled = true
                                        offset.animateTo(
                                            if (decision == "answer") travelPx else -travelPx,
                                            tween(140, easing = FastOutSlowInEasing)
                                        )
                                        if (decision == "answer") onAnswer() else onDecline()
                                    }
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                scope.launch {
                                    offset.snapTo((offset.value + dragAmount).coerceIn(-travelPx, travelPx))
                                    val zone = when {
                                        offset.value >= thresholdPx -> 1
                                        offset.value <= -thresholdPx -> -1
                                        else -> 0
                                    }
                                    if (zone != lastZone) {
                                        lastZone = zone
                                        if (zone != 0) tick()
                                    }
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(if (value < -1f) R.drawable.ic_call_end else R.drawable.ic_call),
                    contentDescription = "Slide right to answer, left to decline",
                    tint = when {
                        value < -1f -> CallRed
                        value > 1f -> CallGreen
                        else -> Color(0xFF1A7F37)
                    },
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

// ---- 2. iPhone (locked incoming call) --------------------------------------

private fun DrawScope.drawIphoneWallpaper() {
    // Reference tones: top blue/teal, amber & brown bokeh left/centre, deep blue right,
    // olive-yellow glow bottom-left and a dark navy vignette at the edges.
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF15283E), Color(0xFF1E3F4A), Color(0xFF1A2B4D), Color(0xFF122036))
        )
    )
    fun blob(cx: Float, cy: Float, r: Float, color: Color, alpha: Float) {
        val c = Offset(size.width * cx, size.height * cy)
        val radius = size.width * r
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color.copy(alpha = alpha),
                    color.copy(alpha = alpha * 0.55f),
                    color.copy(alpha = alpha * 0.20f),
                    Color.Transparent
                ),
                center = c,
                radius = radius
            ),
            radius = radius,
            center = c
        )
    }
    blob(0.50f, 0.05f, 0.50f, Color(0xFF2D6672), 0.55f)
    blob(0.30f, 0.40f, 0.58f, Color(0xFF9C6430), 0.66f)
    blob(0.86f, 0.29f, 0.62f, Color(0xFF294C9A), 0.68f)
    blob(0.78f, 0.64f, 0.58f, Color(0xFF8B5428), 0.56f)
    blob(0.10f, 0.60f, 0.50f, Color(0xFF2F6358), 0.52f)
    blob(0.27f, 0.89f, 0.56f, Color(0xFF7E7832), 0.52f)
    blob(0.02f, 0.93f, 0.48f, Color(0xFF274A7E), 0.45f)
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0x38071018), Color(0x00071018), Color(0x00071018), Color(0x4D071018))
        )
    )
}

@Composable
private fun IphoneIncomingScreen(
    title: String,
    number: String,
    simLabel: String?,
    contactId: Long,
    showRemindMe: Boolean,
    silencedFeedback: Boolean,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onRemindMe: () -> Unit,
    onMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subtitle = simLabel?.takeIf { it.isNotBlank() } ?: if (title != number) number else ""
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind { drawIphoneWallpaper() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(44.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OemCallerAvatar(
                    name = title,
                    number = number,
                    contactId = contactId,
                    size = 64.dp,
                    fallbackBrush = Brush.verticalGradient(listOf(Color(0xFFF3E3A6), Color(0xFFE8CE84))),
                    fallbackTextColor = Color(0xFF4A3A1E),
                    fontSize = 26.sp,
                    modifier = Modifier.shadow(
                        elevation = 6.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.30f),
                        spotColor = Color.Black.copy(alpha = 0.35f)
                    )
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 32.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painterResource(R.drawable.sim_card_2_fill),
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = subtitle,
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            if (silencedFeedback) {
                Spacer(Modifier.height(10.dp))
                OemSilencedPill(onLightBackground = true)
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = if (showRemindMe) Arrangement.SpaceEvenly else Arrangement.Center,
                verticalAlignment = Alignment.Top
            ) {
                if (showRemindMe) {
                    IphoneAction(
                        iconRes = R.drawable.ic_alarm,
                        label = "Remind Me",
                        onClick = {
                            // Like iOS, Remind Me declines the call and sets a reminder.
                            onRemindMe()
                            onDecline()
                        }
                    )
                }
                IphoneAction(
                    iconRes = R.drawable.ic_chat,
                    label = "Message",
                    onClick = onMessage
                )
            }
            Spacer(Modifier.height(30.dp))
            IphoneSlideToAnswer(
                onAnswer = onAnswer,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 336.dp)
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun IphoneAction(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.96f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1
        )
    }
}

/** iOS lock-screen "slide to answer" glass pill with a white knob and green phone icon. */
@Composable
private fun IphoneSlideToAnswer(
    onAnswer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val knobSize = 70.dp
    val barHeight = 80.dp
    val shape = RoundedCornerShape(barHeight / 2)
    BoxWithConstraints(
        modifier = modifier.height(barHeight),
        contentAlignment = Alignment.Center
    ) {
        val limit = (maxWidth - knobSize - 10.dp).coerceAtLeast(64.dp)
        val limitPx = with(density) { limit.toPx() }
        val thresholdPx = limitPx * 0.68f
        val offset = remember(limitPx) { Animatable(0f) }
        var handled by remember(limitPx) { mutableStateOf(false) }
        var dragging by remember(limitPx) { mutableStateOf(false) }
        val value = offset.value
        val progress = (value / limitPx).coerceIn(0f, 1f)
        val pulseTransition = rememberInfiniteTransition(label = "iphonePulse")
        val pulseScale by pulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.22f,
            animationSpec = infiniteRepeatable(animation = tween(1600), repeatMode = RepeatMode.Restart),
            label = "iphonePulseScale"
        )
        val pulseAlpha by pulseTransition.animateFloat(
            initialValue = 0.24f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(animation = tween(1600), repeatMode = RepeatMode.Restart),
            label = "iphonePulseAlpha"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(shape)
                .shadow(
                    elevation = 10.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.25f),
                    spotColor = Color.Black.copy(alpha = 0.35f)
                )
                .background(Color(0x668E8E93), shape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.06f))
                    ),
                    shape
                )
                .border(1.dp, Color.White.copy(alpha = 0.30f + 0.20f * progress), shape)
                .background(Color.White.copy(alpha = 0.10f * progress), shape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "slide to answer",
                color = Color(0xFF0B0B0C).copy(alpha = (0.92f - 0.72f * progress).coerceAtLeast(0.20f)),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier.padding(start = 38.dp)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 5.dp)
                    .offset { IntOffset(value.roundToInt(), 0) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(knobSize)
                        .graphicsLayer {
                            scaleX = pulseScale
                            scaleY = pulseScale
                            alpha = pulseAlpha
                        }
                        .clip(CircleShape)
                        .background(Color.White)
                )
                Box(
                    modifier = Modifier
                        .size(knobSize)
                        .graphicsLayer {
                            val s = if (dragging) 1.05f else 1f
                            scaleX = s
                            scaleY = s
                        }
                        .shadow(
                            elevation = 10.dp,
                            shape = CircleShape,
                            ambientColor = Color.White.copy(alpha = 0.45f),
                            spotColor = Color.Black.copy(alpha = 0.30f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(listOf(Color.White, Color(0xFFF4F4F4), Color(0xFFE6E6E6))),
                            CircleShape
                        )
                        .pointerInput(limitPx, thresholdPx) {
                            var crossed = false
                            fun tick() {
                                try {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } catch (_: Exception) {
                                }
                            }
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    handled = false
                                    dragging = true
                                    crossed = false
                                },
                                onDragCancel = {
                                    dragging = false
                                    crossed = false
                                    scope.launch { offset.animateTo(0f, tween(260, easing = FastOutSlowInEasing)) }
                                },
                                onDragEnd = {
                                    dragging = false
                                    if (handled) return@detectHorizontalDragGestures
                                    if (offset.value >= thresholdPx) {
                                        tick()
                                        scope.launch {
                                            handled = true
                                            offset.animateTo(limitPx, tween(150, easing = FastOutSlowInEasing))
                                            onAnswer()
                                        }
                                    } else {
                                        crossed = false
                                        scope.launch { offset.animateTo(0f, tween(260, easing = FastOutSlowInEasing)) }
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    scope.launch {
                                        offset.snapTo((offset.value + dragAmount).coerceIn(0f, limitPx))
                                        if (!crossed && offset.value >= thresholdPx) {
                                            crossed = true
                                            tick()
                                        }
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_call),
                        contentDescription = "Slide to answer",
                        tint = Color(0xFF34C759),
                        modifier = Modifier.size(33.dp)
                    )
                }
            }
        }
    }
}

// ---- 3. Infinix XOS 16 "Glow Space" ----------------------------------------

private fun DrawScope.drawXosBackground() {
    // Reference (XOS 16 "Glow Space"): muted blue-teal top, warm grey-brown bokeh across
    // the middle, darker teal base with a soft black vignette.
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF1C353C), Color(0xFF29454B), Color(0xFF1D3339), Color(0xFF122429))
        )
    )
    fun blob(cx: Float, cy: Float, r: Float, color: Color, alpha: Float) {
        val c = Offset(size.width * cx, size.height * cy)
        val radius = size.width * r
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color.copy(alpha = alpha),
                    color.copy(alpha = alpha * 0.55f),
                    color.copy(alpha = alpha * 0.20f),
                    Color.Transparent
                ),
                center = c,
                radius = radius
            ),
            radius = radius,
            center = c
        )
    }
    blob(0.22f, 0.20f, 0.62f, Color(0xFF3E6E78), 0.48f)
    blob(0.44f, 0.56f, 0.78f, Color(0xFF8E7560), 0.58f)
    blob(0.80f, 0.46f, 0.62f, Color(0xFFA88C70), 0.44f)
    blob(0.16f, 0.74f, 0.52f, Color(0xFF7A6A58), 0.32f)
    blob(0.56f, 0.95f, 0.66f, Color(0xFF0B181D), 0.60f)
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0x26000000), Color(0x00000000), Color(0x66000000))
        )
    )
}

@Composable
private fun InfinixIncomingScreen(
    title: String,
    number: String,
    simLabel: String?,
    contactId: Long,
    silencedFeedback: Boolean,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showNumber = title != number
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind { drawXosBackground() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(30.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 30.sp,
                lineHeight = 35.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!simLabel.isNullOrBlank() || showNumber) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!simLabel.isNullOrBlank()) {
                        Text(
                            text = simLabel,
                            color = Color.White.copy(alpha = 0.86f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                    if (!simLabel.isNullOrBlank() && showNumber) Spacer(Modifier.width(8.dp))
                    if (showNumber) {
                        Text(
                            text = number,
                            color = Color.White.copy(alpha = 0.86f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (silencedFeedback) {
                Spacer(Modifier.height(10.dp))
                OemSilencedPill(onLightBackground = false)
            }
            Spacer(Modifier.weight(0.85f))
            Box(
                modifier = Modifier
                    .size(148.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.30f),
                        spotColor = Color.Black.copy(alpha = 0.40f)
                    )
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f), CircleShape)
                    .border(1.4.dp, Color.White.copy(alpha = 0.34f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                OemCallerAvatar(
                    name = title,
                    number = number,
                    contactId = contactId,
                    size = 148.dp,
                    fallbackBrush = Brush.verticalGradient(listOf(Color(0xFF5C8F97), Color(0xFF2E5B63))),
                    fallbackTextColor = Color.White,
                    fontSize = 48.sp
                )
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 340.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                XosGlowCircle(
                    iconRes = R.drawable.ic_call_end,
                    label = "Decline",
                    glow = Color(0xFFF03A32),
                    tint = Color.White,
                    solid = true,
                    onClick = onDecline
                )
                XosGlowCircle(
                    iconRes = R.drawable.ic_call,
                    label = "Answer",
                    glow = Color(0xFF3DDC84),
                    tint = Color.White,
                    onClick = onAnswer
                )
            }
            Spacer(Modifier.height(36.dp))
        }
    }
}

@Composable
private fun XosGlowCircle(
    @DrawableRes iconRes: Int,
    label: String,
    glow: Color,
    tint: Color,
    onClick: () -> Unit,
    solid: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    val (pressed, scale) = rememberPressScale(interaction, "xosGlowScale")
    val transition = rememberInfiniteTransition(label = "xosGlowPulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "xosGlowPulseValue"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(108.dp)
                .drawBehind {
                    val haloRadius = size.minDimension / 2f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glow.copy(alpha = 0.30f + 0.20f * pulse),
                                glow.copy(alpha = 0.12f + 0.08f * pulse),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = haloRadius
                        ),
                        radius = haloRadius,
                        center = Offset(size.width / 2f, size.height / 2f)
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .shadow(
                        elevation = if (pressed) 6.dp else 12.dp + 8.dp * pulse,
                        shape = CircleShape,
                        ambientColor = glow.copy(alpha = 0.30f + 0.26f * pulse),
                        spotColor = glow.copy(alpha = 0.36f + 0.30f * pulse)
                    )
                    .clip(CircleShape)
                    .background(
                        if (solid) {
                            Brush.verticalGradient(
                                listOf(
                                    lerp(glow, Color.White, 0.18f),
                                    glow,
                                    lerp(glow, Color.Black, 0.18f)
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.24f),
                                    glow.copy(alpha = 0.22f + 0.12f * pulse),
                                    Color.White.copy(alpha = 0.04f)
                                )
                            )
                        },
                        CircleShape
                    )
                    .background(
                        if (solid) Color.Transparent else Color.White.copy(alpha = 0.10f + 0.04f * pulse),
                        CircleShape
                    )
                    .border(
                        width = if (solid) 1.4.dp else 1.3.dp,
                        brush = if (solid) {
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.55f),
                                    Color.White.copy(alpha = 0.14f),
                                    glow.copy(alpha = 0.50f)
                                )
                            )
                        } else {
                            Brush.sweepGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.30f),
                                    glow.copy(alpha = 0.72f + 0.22f * pulse),
                                    Color.White.copy(alpha = 0.60f),
                                    Color.White.copy(alpha = 0.24f),
                                    Color.White.copy(alpha = 0.30f)
                                )
                            )
                        },
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        onClick = onClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(iconRes),
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.95f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1
        )
    }
}

// ---- 4. Nothing OS (dot-matrix monochrome concept) -------------------------

@Composable
private fun NothingIncomingScreen(
    title: String,
    number: String,
    simLabel: String?,
    contactId: Long,
    silencedFeedback: Boolean,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val avatar = rememberOemAvatar(contactId)
    val dotFont = FontFamily(Font(R.font.silkscreen, FontWeight.Normal))
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val maxLift = 88.dp
    val maxLiftPx = with(density) { maxLift.toPx() }
    val thresholdPx = maxLiftPx * 0.62f
    val offset = remember(maxLiftPx) { Animatable(0f) }
    var handled by remember(maxLiftPx) { mutableStateOf(false) }
    var dragging by remember(maxLiftPx) { mutableStateOf(false) }
    val lift = (-offset.value).coerceAtLeast(0f)
    val progress = (lift / thresholdPx).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!simLabel.isNullOrBlank()) {
                    Icon(
                        painterResource(R.drawable.sim_card_2_fill),
                        contentDescription = null,
                        tint = Color(0xFF9A9A9A),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = simLabel,
                        color = Color(0xFFB0B0B0),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                } else if (title != number) {
                    Text(
                        text = number,
                        color = Color(0xFF9A9A9A),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 6.dp)
            ) {
                if (avatar != null) {
                    Image(
                        bitmap = avatar,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF1E1E1E), Color(0xFF090909), Color.Black)
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(y = (-18).dp)
                            .size(112.dp)
                            .border(2.dp, Color(0xFF6B6B6B), CircleShape)
                            .clip(CircleShape)
                            .background(Color(0xFF141414)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = PhoneUtils.initials(title, number),
                            color = Color.White,
                            fontFamily = dotFont,
                            fontSize = 34.sp
                        )
                    }
                }
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.22f),
                                0.24f to Color.Transparent,
                                0.52f to Color.Transparent,
                                0.80f to Color.Black,
                                1f to Color.Black
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title.uppercase(),
                        color = Color.White,
                        fontFamily = dotFont,
                        fontSize = 29.sp,
                        lineHeight = 36.sp,
                        letterSpacing = 3.sp,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFE11B22))
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "is calling...",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                    if (silencedFeedback) {
                        Spacer(Modifier.height(8.dp))
                        OemSilencedPill(onLightBackground = false)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp)
                    .pointerInput(maxLiftPx, thresholdPx) {
                        var crossed = false
                        fun tick() {
                            try {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } catch (_: Exception) {
                            }
                        }
                        detectVerticalDragGestures(
                            onDragStart = {
                                handled = false
                                dragging = true
                                crossed = false
                            },
                            onDragCancel = {
                                dragging = false
                                crossed = false
                                scope.launch { offset.animateTo(0f, tween(260, easing = FastOutSlowInEasing)) }
                            },
                            onDragEnd = {
                                dragging = false
                                if (handled) return@detectVerticalDragGestures
                                if (-offset.value >= thresholdPx) {
                                    tick()
                                    scope.launch {
                                        handled = true
                                        offset.animateTo(-maxLiftPx, tween(150, easing = FastOutSlowInEasing))
                                        onAnswer()
                                    }
                                } else {
                                    crossed = false
                                    scope.launch { offset.animateTo(0f, tween(260, easing = FastOutSlowInEasing)) }
                                }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                scope.launch {
                                    offset.snapTo((offset.value + dragAmount).coerceIn(-maxLiftPx, 0f))
                                    if (!crossed && -offset.value >= thresholdPx) {
                                        crossed = true
                                        tick()
                                    }
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val ringScale = 1f + 0.04f * progress
                Box(
                    modifier = Modifier
                        .size(256.dp)
                        .graphicsLayer {
                            scaleX = ringScale
                            scaleY = ringScale
                        }
                        .clip(CircleShape)
                        .background(Color(0xFF0D0D0D))
                        .border(1.dp, Color.White.copy(alpha = 0.05f + 0.10f * progress), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF121212))
                )
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF181818))
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(0, offset.value.roundToInt()) }
                        .size(86.dp)
                        .graphicsLayer {
                            val s = if (dragging) 1.05f else 1f
                            scaleX = s
                            scaleY = s
                        }
                        .shadow(
                            elevation = 12.dp,
                            shape = CircleShape,
                            ambientColor = Color.White.copy(alpha = 0.25f),
                            spotColor = Color.Black.copy(alpha = 0.55f)
                        )
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_call),
                        contentDescription = "Swipe up to answer",
                        tint = Color.Black,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            ambientColor = Color(0xFFE01B22).copy(alpha = 0.45f),
                            spotColor = Color(0xFFE01B22).copy(alpha = 0.50f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFF0423B), Color(0xFFE01B22), Color(0xFFC5151B))
                            )
                        )
                        .clickable(onClick = onDecline),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_call_end),
                        contentDescription = "Decline",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Decline",
                    color = Color(0xFF9A9A9A),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ---- Live-preview miniatures (204 dp card) ---------------------------------

/** Miniature OEM pickup screen shown in the Answering style / Personalize live preview card. */
@Composable
internal fun OemIncomingPreview(
    style: String,
    callerName: String,
    modifier: Modifier = Modifier
) {
    val title = callerName.ifBlank { "Mom" }
    val number = "+91 98765 43210"
    when (style) {
        "google" -> GooglePreview(title = title, number = number, modifier = modifier)
        "iphone" -> IphonePreview(title = title, modifier = modifier)
        "infinix" -> InfinixPreview(title = title, number = number, modifier = modifier)
        "nothing" -> NothingPreview(title = title, modifier = modifier)
    }
}

@Composable
private fun GooglePreview(title: String, number: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFF6F4EA), Color(0xFFEFECE0))))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                color = Color(0xFF1B1C17),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Work", color = Color(0xFF45473F), fontSize = 8.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(5.dp))
                Text(number, color = Color(0xFF5A5C52), fontSize = 8.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.weight(0.9f))
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF63D46B), Color(0xFF2DB44B))),
                        CircleShape
                    )
                    .padding(3.dp)
                    .background(Color(0xFFF4F2E8), CircleShape)
                    .padding(1.2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(Color(0xFF7BC67B), Color(0xFF3D9A50)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = PhoneUtils.initials(title, number),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.weight(1.15f))
            val msgShape = RoundedCornerShape(3.5.dp)
            Row(
                modifier = Modifier
                    .clip(msgShape)
                    .border(0.8.dp, Color(0xFF8E9086).copy(alpha = 0.90f), msgShape)
                    .padding(horizontal = 8.dp, vertical = 2.5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painterResource(R.drawable.ic_chat),
                    contentDescription = null,
                    tint = Color(0xFF2B2C26),
                    modifier = Modifier.size(8.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text("Message", color = Color(0xFF23241E), fontSize = 8.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(7.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(29.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFE7E3D4), Color(0xFFDDD9C8))))
            ) {
                Text(
                    "Decline",
                    color = Color(0xFF1F201B),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 10.dp)
                )
                Text(
                    "Answer",
                    color = Color(0xFF1F201B),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 11.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(38.dp)
                        .height(23.dp)
                        .shadow(2.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_call),
                        contentDescription = null,
                        tint = Color(0xFF1A7F37),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun IphonePreview(title: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind { drawIphoneWallpaper() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(25.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(Color(0xFFF3E3A6), Color(0xFFE8CE84)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = PhoneUtils.initials(title, "0"),
                        color = Color(0xFF4A3A1E),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painterResource(R.drawable.sim_card_2_fill),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(6.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            "J mobile",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        painterResource(R.drawable.ic_alarm),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text("Remind Me", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Medium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        painterResource(R.drawable.ic_chat),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text("Message", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(9.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .height(31.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x668E8E93), RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.06f))),
                        RoundedCornerShape(16.dp)
                    )
                    .border(0.8.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
            ) {
                Text(
                    text = "slide to answer",
                    color = Color(0xFF0B0B0C),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(start = 14.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(3.dp)
                        .size(25.dp)
                        .shadow(2.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_call),
                        contentDescription = null,
                        tint = Color(0xFF34C759),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InfinixPreview(title: String, number: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind { drawXosBackground() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = number,
                color = Color.White.copy(alpha = 0.86f),
                fontSize = 8.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.weight(0.8f))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(Color(0xFF5C8F97), Color(0xFF2E5B63)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = PhoneUtils.initials(title, number),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                XosPreviewButton(
                    iconRes = R.drawable.ic_call_end,
                    label = "Decline",
                    glow = Color(0xFFF03A32),
                    solid = true
                )
                XosPreviewButton(
                    iconRes = R.drawable.ic_call,
                    label = "Answer",
                    glow = Color(0xFF3DDC84)
                )
            }
        }
    }
}

@Composable
private fun XosPreviewButton(
    @DrawableRes iconRes: Int,
    label: String,
    glow: Color,
    solid: Boolean = false
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .shadow(5.dp, CircleShape, ambientColor = glow.copy(alpha = 0.50f), spotColor = glow.copy(alpha = 0.55f))
                .clip(CircleShape)
                .background(
                    if (solid) {
                        Brush.verticalGradient(listOf(Color(0xFFF0423B), glow, Color(0xFFC5151B)))
                    } else {
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.22f), glow.copy(alpha = 0.24f), Color.White.copy(alpha = 0.04f))
                        )
                    },
                    CircleShape
                )
                .background(if (solid) Color.Transparent else Color.White.copy(alpha = 0.12f), CircleShape)
                .border(1.dp, if (solid) Color.White.copy(alpha = 0.45f) else glow.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(iconRes),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color.White.copy(alpha = 0.95f), fontSize = 7.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun NothingPreview(title: String, modifier: Modifier = Modifier) {
    val dotFont = FontFamily(Font(R.font.silkscreen, FontWeight.Normal))
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(R.drawable.sim_card_2_fill),
                    contentDescription = null,
                    tint = Color(0xFF9A9A9A),
                    modifier = Modifier.size(6.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text("Work", color = Color(0xFFB0B0B0), fontSize = 6.sp, fontWeight = FontWeight.Medium)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF262626), Color(0xFF0B0B0B), Color.Black))
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = (-7).dp)
                        .size(36.dp)
                        .border(1.dp, Color(0xFF6B6B6B), CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xFF141414)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = PhoneUtils.initials(title, "0"),
                        color = Color.White,
                        fontFamily = dotFont,
                        fontSize = 11.sp
                    )
                }
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title.uppercase(),
                        color = Color.White,
                        fontFamily = dotFont,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFE11B22))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text("is calling...", color = Color.White, fontSize = 6.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .height(98.dp)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0D0D0D))
                )
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF121212))
                )
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF181818))
                )
                Box(
                    modifier = Modifier
                        .size(31.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_call),
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFFF0423B), Color(0xFFE01B22), Color(0xFFC5151B)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_call_end),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(9.dp)
                )
            }
        }
    }
}
