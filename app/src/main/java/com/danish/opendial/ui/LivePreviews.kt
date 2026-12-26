package com.danish.opendial.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.R
import com.danish.opendial.data.Favourite
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.ui.theme.CallGreen
import com.danish.opendial.ui.theme.CallRed
import com.danish.opendial.ui.theme.LocalAccentColor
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
                .clip(CircleShape)
                .background(bg),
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
private fun GestureHintLine(text: String, color: Color) {
    Text(
        text,
        color = color,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.35f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

/** Miniature incoming-call controls matching the real in-call screen for the chosen style and gesture. */
@Composable
private fun PreviewCallControls(style: String, gesture: String) {
    val effective = AnswerGestureResolve.resolve(gesture, style)
    if (effective != "buttons") {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val green = CallGreen
                    val red = CallRed
                    when (effective) {
                        "swipe_up" -> {
                            GestureHintLine("↑  Swipe up to answer", green)
                            GestureHintLine("↓  Swipe down to decline", red)
                        }
                        "swipe_up_only" -> {
                            GestureHintLine("↑  Slide up to answer", green)
                            GestureHintLine("↓  Swipe down does nothing", Color.White.copy(alpha = 0.65f))
                        }
                        "swipe_right" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GestureHintLine("← Decline", red)
                            GestureHintLine("Answer →", green)
                        }
                        "swipe_left" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GestureHintLine("← Answer", green)
                            GestureHintLine("Decline →", red)
                        }
                        else -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GestureHintLine("↑ Answer", green)
                                GestureHintLine("Answer →", green)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GestureHintLine("↓ Decline", red)
                                GestureHintLine("← Decline", red)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (effective == "swipe_up_only") {
                    PreviewCircle(R.drawable.ic_call_end, CallRed, 32.dp, 14.dp, "Decline")
                }
                PreviewCircle(R.drawable.ic_call, CallGreen, 36.dp, 16.dp)
            }
        }
        return
    }

    when (style) {
        "banner" -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.93f))
                .padding(vertical = 6.dp, horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(CallRed),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_call_end), null, tint = Color.White, modifier = Modifier.size(15.dp))
            }
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(CallGreen),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_call), null, tint = Color.White, modifier = Modifier.size(15.dp))
            }
        }
        "glow" -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PreviewCircle(R.drawable.ic_call_end, CallRed, 34.dp, 15.dp, "Decline")
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.Center) {
                    Box(Modifier.size(54.dp).clip(CircleShape).background(CallGreen.copy(alpha = 0.30f)))
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(CallGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(R.drawable.ic_call), null, tint = Color.White, modifier = Modifier.size(17.dp))
                    }
                }
                Text("Answer", color = Color.White.copy(alpha = 0.85f), fontSize = 9.sp, fontWeight = FontWeight.Medium)
            }
        }
        "aura" -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(50))
                        .background(CallRed.copy(alpha = 0.20f))
                        .border(1.dp, CallRed.copy(alpha = 0.55f), RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_call_end), null, tint = CallRed, modifier = Modifier.size(18.dp))
                }
                Text("Decline", color = Color.White.copy(alpha = 0.85f), fontSize = 9.sp, fontWeight = FontWeight.Medium)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(50))
                        .background(CallGreen.copy(alpha = 0.22f))
                        .border(1.dp, CallGreen.copy(alpha = 0.60f), RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_call), null, tint = CallGreen, modifier = Modifier.size(18.dp))
                }
                Text("Answer", color = Color.White.copy(alpha = 0.85f), fontSize = 9.sp, fontWeight = FontWeight.Medium)
            }
        }
        "compact" -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PreviewCircle(R.drawable.ic_call_end, CallRed, 30.dp, 13.dp)
            PreviewCircle(R.drawable.ic_call, CallGreen, 30.dp, 13.dp)
        }
        "google", "fullscreen" -> Row(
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
    summaryEnabled: Boolean,
    voicemail: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(CallGreen.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_check_circle),
                    contentDescription = null,
                    tint = CallGreen,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (summaryEnabled) "After-call summary" else "After-call summary is off",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (summaryEnabled) "Mom · 0:42 · Call again / Add note"
                    else "You go straight back to Home after a call",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(6.dp))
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
