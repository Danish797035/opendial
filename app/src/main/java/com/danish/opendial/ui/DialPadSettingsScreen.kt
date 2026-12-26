package com.danish.opendial.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.ui.components.SwitchRow
import com.danish.opendial.ui.components.TopBar
import kotlin.math.roundToInt

private val ShapeIds = listOf("circle", "rounded", "square")

private fun shapeFor(id: String): Shape = when (id) {
    "rounded" -> RoundedCornerShape(24.dp)
    "square" -> RoundedCornerShape(10.dp)
    else -> CircleShape
}

@Composable
fun DialPadSettingsScreen(vm: DialerViewModel, onBack: () -> Unit) {
    val settings = vm.custom.settings
    val accent = MaterialTheme.colorScheme.primary
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val previewKeyBg = if (dark) Color(0xFF262326) else Color(0xFFF3F2F6)
    val previewDigit = if (dark) Color(0xFFF3EEF1) else Color(0xFF1B161C)
    val previewLetter = previewDigit.copy(alpha = 0.60f)

    // Local slider values update the preview immediately; settings are saved on release.
    var keySize by remember(settings.dialPadKeySize) { mutableStateOf(settings.dialPadKeySize.toFloat()) }
    var digitSize by remember(settings.dialPadDigitSize) { mutableStateOf(settings.dialPadDigitSize.toFloat()) }
    var gap by remember(settings.dialPadGap) { mutableStateOf(settings.dialPadGap.toFloat()) }

    val previewKeyShape = shapeFor(settings.dialPadShape)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Dial pad size & style", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            // ---- Live preview ------------------------------------------------
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Live preview",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "123",
                        fontSize = 32.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Medium,
                        color = previewDigit
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(gap.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DialpadKey(
                            digit = "1",
                            letters = "",
                            badge = "voicemail",
                            digitColor = previewDigit,
                            letterColor = previewLetter,
                            accentColor = accent,
                            keyColor = previewKeyBg,
                            size = keySize.dp,
                            digitSize = digitSize.roundToInt(),
                            shape = previewKeyShape,
                            showLetters = settings.dialPadShowLetters,
                            haptic = false,
                            onClick = {},
                            onLongClick = {}
                        )
                        DialpadKey(
                            digit = "2",
                            letters = "ABC",
                            badge = "",
                            digitColor = previewDigit,
                            letterColor = previewLetter,
                            accentColor = accent,
                            keyColor = previewKeyBg,
                            size = keySize.dp,
                            digitSize = digitSize.roundToInt(),
                            shape = previewKeyShape,
                            showLetters = settings.dialPadShowLetters,
                            haptic = false,
                            onClick = {},
                            onLongClick = {}
                        )
                        DialpadKey(
                            digit = "3",
                            letters = "DEF",
                            badge = "",
                            digitColor = previewDigit,
                            letterColor = previewLetter,
                            accentColor = accent,
                            keyColor = previewKeyBg,
                            size = keySize.dp,
                            digitSize = digitSize.roundToInt(),
                            shape = previewKeyShape,
                            showLetters = settings.dialPadShowLetters,
                            haptic = false,
                            onClick = {},
                            onLongClick = {}
                        )
                    }
                }
            }

            // ---- Size sliders ------------------------------------------------
            Column(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                Text(
                    "Key size · ${keySize.roundToInt()} dp",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = keySize,
                    onValueChange = { keySize = it },
                    onValueChangeFinished = {
                        vm.updateSettings { it.copy(dialPadKeySize = keySize.roundToInt()) }
                    },
                    valueRange = 56f..88f,
                    steps = 15
                )
                Text(
                    "Digit size · ${digitSize.roundToInt()} sp",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = digitSize,
                    onValueChange = { digitSize = it },
                    onValueChangeFinished = {
                        vm.updateSettings { it.copy(dialPadDigitSize = digitSize.roundToInt()) }
                    },
                    valueRange = 20f..38f,
                    steps = 17
                )
                Text(
                    "Key spacing · ${gap.roundToInt()} dp",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = gap,
                    onValueChange = { gap = it },
                    onValueChangeFinished = {
                        vm.updateSettings { it.copy(dialPadGap = gap.roundToInt()) }
                    },
                    valueRange = 4f..18f,
                    steps = 13
                )
            }

            // ---- Key shape ---------------------------------------------------
            Text(
                "Key shape",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShapeIds.forEach { id ->
                    val selected = settings.dialPadShape == id
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                vm.updateSettings { it.copy(dialPadShape = id) }
                            }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(shapeFor(id))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "5",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            dialPadShapeLabel(id),
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // ---- Switches ----------------------------------------------------
            SwitchRow(
                title = "Show letters (ABC)",
                subtitle = "Show the letter groups under each dial pad digit",
                iconRes = R.drawable.language_fill,
                checked = settings.dialPadShowLetters,
                onCheckedChange = { value ->
                    vm.updateSettings { it.copy(dialPadShowLetters = value) }
                }
            )
            SwitchRow(
                title = "Key press vibration",
                subtitle = "Vibrate lightly every time a key is pressed",
                iconRes = R.drawable.vibration_fill,
                checked = settings.dialPadHaptic,
                onCheckedChange = { value ->
                    vm.updateSettings { it.copy(dialPadHaptic = value) }
                }
            )
            SwitchRow(
                title = "Dial pad tone",
                subtitle = "Play a DTMF tone when you tap dial pad keys",
                iconRes = R.drawable.dialpad_fill_pref,
                checked = vm.uiPrefs.dialPadTone,
                onCheckedChange = { value ->
                    vm.updateUiPrefs { it.copy(dialPadTone = value) }
                }
            )
            SwitchRow(
                title = "Operator/SIM name",
                subtitle = "Show operator and SIM name under the dial pad",
                iconRes = R.drawable.info_fill,
                checked = vm.uiPrefs.showOperator,
                onCheckedChange = { value ->
                    vm.updateUiPrefs { it.copy(showOperator = value) }
                }
            )

            Spacer(Modifier.height(8.dp))
            Row(Modifier.padding(horizontal = 16.dp)) {
                OutlinedButton(
                    onClick = {
                        vm.updateSettings {
                            it.copy(
                                dialPadKeySize = 72,
                                dialPadDigitSize = 29,
                                dialPadGap = 10,
                                dialPadShape = "circle",
                                dialPadShowLetters = true,
                                dialPadHaptic = true
                            )
                        }
                        vm.updateUiPrefs { it.copy(dialPadTone = true, showOperator = false) }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painterResource(R.drawable.autorenew_fill),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Reset dial pad to defaults")
                }
            }
            Text(
                "Changes are saved on this phone and apply to the dial pad immediately. Dial pad appearance is also included in backups.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }
    }
}
