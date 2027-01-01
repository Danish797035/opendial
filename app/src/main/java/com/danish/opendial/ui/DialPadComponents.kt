package com.danish.opendial.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.R
import com.danish.opendial.data.AppCustomSettings

/** One-tap dial pad size presets from Mini (30 dp) to XL (88 dp). */
data class DialPadSizePreset(
    val id: String,
    val label: String,
    val keySize: Int,
    val digitSize: Int,
    val letterSize: Int,
    val rowGap: Int,
    val columnGap: Int,
    val sidePad: Int,
    val topPad: Int,
    val bottomPad: Int
)

val DialPadSizePresets: List<DialPadSizePreset> = listOf(
    DialPadSizePreset("mini", "Mini", 30, 12, 6, 3, 3, 14, 2, 2),
    DialPadSizePreset("compact", "Compact", 38, 15, 7, 4, 4, 14, 3, 3),
    DialPadSizePreset("normal", "Normal", 56, 22, 9, 6, 6, 16, 4, 4),
    DialPadSizePreset("large", "Large", 72, 28, 11, 8, 8, 14, 6, 6),
    DialPadSizePreset("xl", "XL", 88, 34, 14, 10, 10, 10, 8, 8)
)

/** True when every size / spacing / padding value currently matches [preset]. */
internal fun dialPadPresetMatches(settings: AppCustomSettings, preset: DialPadSizePreset): Boolean =
    settings.dialPadKeySize == preset.keySize &&
        settings.dialPadDigitSize == preset.digitSize &&
        settings.dialPadLetterSize == preset.letterSize &&
        settings.dialPadGap == preset.rowGap &&
        settings.dialPadColumnGap == preset.columnGap &&
        settings.dialPadSidePadding == preset.sidePad &&
        settings.dialPadTopPadding == preset.topPad &&
        settings.dialPadBottomPadding == preset.bottomPad

/** Shared Mini / Compact / Normal / Large / XL preset row used by both customization surfaces. */
@Composable
internal fun DialPadSizePresetRow(
    settings: AppCustomSettings,
    accent: Color,
    unselectedColor: Color,
    onSelect: (DialPadSizePreset) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DialPadSizePresets.forEach { preset ->
            val selected = dialPadPresetMatches(settings, preset)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) accent.copy(alpha = 0.10f) else unselectedColor)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onSelect(preset) }
                    .padding(vertical = 8.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    preset.label,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    "${preset.keySize} dp",
                    fontSize = 9.5.sp,
                    color = if (selected) accent.copy(alpha = 0.85f)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Material-style call button: circular ripple, spring press scale and elevation when a
 * number is ready. It always consumes taps (even while disabled) so tapping the disabled
 * button inside the popup never reaches the dismiss backdrop behind it.
 */
@Composable
internal fun DialPadCallButton(
    size: Dp,
    width: Dp = size,
    shape: Shape,
    enabled: Boolean,
    background: Color,
    disabledBackground: Color,
    iconTint: Color,
    disabledIconTint: Color,
    elevation: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dialPadCallScale"
    )
    Box(
        modifier = modifier
            .size(width = width, height = size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(if (enabled) elevation else 0.dp, shape, clip = false)
            .clip(shape)
            .then(
                if (enabled) Modifier.liquidColorFill(background, shape, borderAlpha = 0.55f, borderWidth = 1.dp)
                else Modifier.background(disabledBackground)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = if (enabled) LocalIndication.current else null
            ) {
                if (enabled) onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(R.drawable.ic_call),
            contentDescription = "Call",
            tint = if (enabled) iconTint else disabledIconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Top drag handle of a popup dial pad. While resizing it turns into an inline
 * "Size N dp" pill inside the card, so the badge never floats over Home's search bar.
 */
@Composable
internal fun DialPadResizeHandle(
    resizing: Boolean,
    keySize: Int,
    handleColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(96.dp)
            .height(30.dp),
        contentAlignment = Alignment.Center
    ) {
        if (resizing) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(handleColor.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    "Size $keySize dp",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                    maxLines = 1
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(handleColor.copy(alpha = 0.42f))
            )
        }
    }
}
