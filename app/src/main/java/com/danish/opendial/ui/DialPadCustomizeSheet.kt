package com.danish.opendial.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** One-tap dial pad size presets (chhota / normal / bada / extra bada). */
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
    DialPadSizePreset("compact", "Compact", 48, 16, 8, 4, 4, 12, 4, 4),
    DialPadSizePreset("normal", "Normal", 68, 24, 10, 8, 8, 20, 8, 8),
    DialPadSizePreset("large", "Large", 80, 28, 12, 10, 10, 16, 10, 10),
    DialPadSizePreset("xl", "Extra large", 90, 32, 14, 12, 12, 12, 12, 12)
)

/**
 * Bottom-sheet customization panel opened from the Dial Pad itself: size presets,
 * individual size/spacing/padding sliders, background, shape, key style and switches,
 * all with a live scaled preview.
 */
@Composable
fun DialPadCustomizeSheet(
    vm: DialerViewModel,
    systemDark: Boolean,
    onDismiss: () -> Unit,
    onOpenFullSettings: () -> Unit
) {
    val settings = vm.custom.settings
    val accent = MaterialTheme.colorScheme.primary
    val palette = dialPadPalette(settings.dialPadBackground, systemDark, accent)

    var keySize by remember(settings.dialPadKeySize) { mutableStateOf(settings.dialPadKeySize.toFloat()) }
    var digitSize by remember(settings.dialPadDigitSize) { mutableStateOf(settings.dialPadDigitSize.toFloat()) }
    var letterSize by remember(settings.dialPadLetterSize) { mutableStateOf(settings.dialPadLetterSize.toFloat()) }
    var corner by remember(settings.dialPadCorner) { mutableStateOf(settings.dialPadCorner.toFloat()) }
    var rowGap by remember(settings.dialPadGap) { mutableStateOf(settings.dialPadGap.toFloat()) }
    var columnGap by remember(settings.dialPadColumnGap) { mutableStateOf(settings.dialPadColumnGap.toFloat()) }
    var sidePad by remember(settings.dialPadSidePadding) { mutableStateOf(settings.dialPadSidePadding.toFloat()) }
    var topPad by remember(settings.dialPadTopPadding) { mutableStateOf(settings.dialPadTopPadding.toFloat()) }
    var bottomPad by remember(settings.dialPadBottomPadding) { mutableStateOf(settings.dialPadBottomPadding.toFloat()) }
    var verticalPos by remember(settings.dialPadVerticalPosition) { mutableStateOf(settings.dialPadVerticalPosition.toFloat()) }

    val previewShape = dialPadShapeFor(settings.dialPadShape, keySize, corner.roundToInt())
    val previewVisual = dialPadKeyVisual(settings.dialPadKeyStyle, palette.dark)
    val (digitFontFamily, digitFontWeight) = dialPadDigitFont(settings.dialPadFont)
    // Live preview settings include in-progress slider values before release saves them.
    val previewSettings = settings.copy(
        dialPadKeySize = keySize.roundToInt(),
        dialPadDigitSize = digitSize.roundToInt(),
        dialPadLetterSize = letterSize.roundToInt(),
        dialPadGap = rowGap.roundToInt(),
        dialPadColumnGap = columnGap.roundToInt(),
        dialPadSidePadding = sidePad.roundToInt(),
        dialPadTopPadding = topPad.roundToInt(),
        dialPadBottomPadding = bottomPad.roundToInt(),
        dialPadCorner = corner.roundToInt(),
        dialPadVerticalPosition = verticalPos.roundToInt()
    )
    val operatorLabel = rememberOperatorLabel()
    val pulse = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val activePreset = DialPadSizePresets.firstOrNull { preset ->
        settings.dialPadKeySize == preset.keySize &&
            settings.dialPadDigitSize == preset.digitSize &&
            settings.dialPadLetterSize == preset.letterSize &&
            settings.dialPadGap == preset.rowGap &&
            settings.dialPadColumnGap == preset.columnGap &&
            settings.dialPadSidePadding == preset.sidePad &&
            settings.dialPadTopPadding == preset.topPad &&
            settings.dialPadBottomPadding == preset.bottomPad
    }

    BackHandler { onDismiss() }

    Box(Modifier.fillMaxSize()) {
        // Scrim
        val scrimInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(interactionSource = scrimInteraction, indication = null, onClick = onDismiss)
        )

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.9f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 24.dp
        ) {
            val sheetInteraction = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(interactionSource = sheetInteraction, indication = null) {}
                    .navigationBarsPadding()
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Customize dial pad",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "All settings",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenFullSettings)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(38.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = "Close customization",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 18.dp)
                ) {
                    // ---- Live preview -----------------------------------------
                    if (settings.dialPadLook == "dock") {
                        DialPadDockPreview(
                            settings = previewSettings,
                            systemDark = systemDark,
                            accent = accent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = pulse.value
                                    scaleY = pulse.value
                                },
                            showOperator = vm.uiPrefs.showOperator,
                            operatorName = operatorLabel
                        )
                    } else {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Brush.verticalGradient(listOf(palette.top, palette.bottom)))
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(20.dp))
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val available = (maxWidth.value - 6f).coerceAtLeast(120f)
                            val contentWidth = 3f * keySize + 2f * columnGap + 2f * sidePad
                            val scale = minOf(0.84f, available / contentWidth.coerceAtLeast(1f)).coerceAtLeast(0.35f)
                            val pKey = (keySize * scale).dp
                            val pDigit = (digitSize * scale).roundToInt().coerceAtLeast(10)
                            val pLetter = (letterSize * scale).roundToInt().coerceAtLeast(8)
                            val pRowGap = (rowGap * scale).dp
                            val pColGap = (columnGap * scale).dp
                            val pSide = (sidePad * scale).dp
                            val pTop = (topPad * 0.45f * scale).dp
                            val pBottom = (bottomPad * 0.45f * scale).dp
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = pulse.value
                                    scaleY = pulse.value
                                }
                            ) {
                                Text(
                                    "Preview · ${activePreset?.label ?: "Custom"} · ${(scale * 100).roundToInt()}%",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.subtle
                                )
                                Spacer(Modifier.height((verticalPos / 100f * 22f).dp))
                                if (settings.dialPadShowNumberCard) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        "123",
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = digitFontFamily,
                                        color = palette.digit
                                    )
                                }
                                Spacer(Modifier.height(5.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = pSide, end = pSide, top = pTop, bottom = pBottom),
                                    verticalArrangement = Arrangement.spacedBy(pRowGap, Alignment.CenterVertically),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val rows = listOf(
                                        listOf(Triple("1", "", "voicemail"), Triple("2", "ABC", ""), Triple("3", "DEF", "")),
                                        listOf(Triple("4", "GHI", ""), Triple("5", "JKL", ""), Triple("6", "MNO", ""))
                                    )
                                    rows.forEach { rowKeys ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(pColGap, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            rowKeys.forEach { (digit, letters, badge) ->
                                                Box(
                                                    modifier = Modifier.shadow(
                                                        elevation = previewVisual.shadowElevation,
                                                        shape = previewShape,
                                                        clip = false
                                                    )
                                                ) {
                                                    DialpadKey(
                                                        digit = digit,
                                                        letters = letters,
                                                        badge = badge,
                                                        digitColor = palette.digit,
                                                        letterColor = palette.letter,
                                                        accentColor = accent,
                                                        keyColor = previewVisual.keyColor,
                                                        size = pKey,
                                                        digitSize = pDigit,
                                                        shape = previewShape,
                                                        showLetters = settings.dialPadShowLetters,
                                                        haptic = false,
                                                        letterSize = pLetter,
                                                        borderColor = previewVisual.borderColor,
                                                        digitFontFamily = digitFontFamily,
                                                        digitFontWeight = digitFontWeight,
                                                        onClick = {},
                                                        onLongClick = {}
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                    }

                    Spacer(Modifier.height(10.dp))

                    // ---- Look -------------------------------------------------
                    SheetTitle("Dial pad look")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DialPadLooks.forEach { id ->
                            val selected = settings.dialPadLook == id
                            val dock = id == "dock"
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) accent.copy(alpha = 0.10f)
                                        else MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        scope.launch {
                                            pulse.snapTo(0.94f)
                                            pulse.animateTo(1f, animationSpec = tween(240))
                                        }
                                        vm.updateSettings { it.copy(dialPadLook = id) }
                                    }
                                    .padding(vertical = 9.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    dialPadLookLabel(id),
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    if (dock) "Rounded dock panel" else "Full custom grid",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // ---- Size presets ----------------------------------------
                    SheetTitle("Dial pad size")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DialPadSizePresets.forEach { preset ->
                            val selected = settings.dialPadKeySize == preset.keySize &&
                                settings.dialPadDigitSize == preset.digitSize &&
                                settings.dialPadLetterSize == preset.letterSize &&
                                settings.dialPadGap == preset.rowGap &&
                                settings.dialPadColumnGap == preset.columnGap &&
                                settings.dialPadSidePadding == preset.sidePad &&
                                settings.dialPadTopPadding == preset.topPad &&
                                settings.dialPadBottomPadding == preset.bottomPad
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) accent.copy(alpha = 0.10f)
                                        else MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        scope.launch {
                                            pulse.snapTo(0.94f)
                                            pulse.animateTo(1f, animationSpec = tween(240))
                                        }
                                        vm.updateSettings {
                                            it.copy(
                                                dialPadKeySize = preset.keySize,
                                                dialPadDigitSize = preset.digitSize,
                                                dialPadLetterSize = preset.letterSize,
                                                dialPadGap = preset.rowGap,
                                                dialPadColumnGap = preset.columnGap,
                                                dialPadSidePadding = preset.sidePad,
                                                dialPadTopPadding = preset.topPad,
                                                dialPadBottomPadding = preset.bottomPad
                                            )
                                        }
                                    }
                                    .padding(vertical = 9.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    preset.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                                Text(
                                    "${preset.keySize} dp",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // ---- Sliders ---------------------------------------------
                    SheetTitle("Size & text")
                    SheetSlider("Key size", "${keySize.roundToInt()} dp", keySize, 44f..92f, 23,
                        onChange = { keySize = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadKeySize = keySize.roundToInt()) } })
                    SheetSlider("Digit size", "${digitSize.roundToInt()} sp", digitSize, 16f..40f, 23,
                        onChange = { digitSize = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadDigitSize = digitSize.roundToInt()) } })
                    SheetSlider("Letters size", "${letterSize.roundToInt()} sp", letterSize, 8f..18f, 9,
                        onChange = { letterSize = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadLetterSize = letterSize.roundToInt()) } })
                    if (settings.dialPadLook == "classic") {
                        SheetSlider("Corner roundness", "${corner.roundToInt()}%", corner, 8f..50f, 20,
                            onChange = { corner = it },
                            onFinished = { vm.updateSettings { it.copy(dialPadCorner = corner.roundToInt()) } })
                    }

                    SheetTitle("Spacing & padding")
                    SheetSlider("Row spacing", "${rowGap.roundToInt()} dp", rowGap, 2f..24f, 21,
                        onChange = { rowGap = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadGap = rowGap.roundToInt()) } })
                    SheetSlider("Column spacing", "${columnGap.roundToInt()} dp", columnGap, 2f..24f, 21,
                        onChange = { columnGap = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadColumnGap = columnGap.roundToInt()) } })
                    SheetSlider("Left / right padding", "${sidePad.roundToInt()} dp", sidePad, 0f..40f, 19,
                        onChange = { sidePad = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadSidePadding = sidePad.roundToInt()) } })
                    SheetSlider("Top padding", "${topPad.roundToInt()} dp", topPad, 0f..40f, 19,
                        onChange = { topPad = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadTopPadding = topPad.roundToInt()) } })
                    SheetSlider("Bottom padding", "${bottomPad.roundToInt()} dp", bottomPad, 0f..40f, 19,
                        onChange = { bottomPad = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadBottomPadding = bottomPad.roundToInt()) } })

                    // ---- Vertical position (top -> bottom) --------------------
                    SheetTitle("Position on screen")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DialPadVerticalPresets.forEach { (label, value) ->
                            val selected = settings.dialPadVerticalPosition == value
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) accent.copy(alpha = 0.10f)
                                        else MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        verticalPos = value.toFloat()
                                        vm.updateSettings { it.copy(dialPadVerticalPosition = value) }
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    SheetSlider(
                        "Top to bottom",
                        "${verticalPos.roundToInt()}%",
                        verticalPos,
                        0f..100f,
                        19,
                        onChange = { verticalPos = it },
                        onFinished = {
                            vm.updateSettings { it.copy(dialPadVerticalPosition = verticalPos.roundToInt()) }
                        }
                    )

                    // ---- Background ------------------------------------------
                    SheetTitle("Background")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DialPadBgPresets.forEach { preset ->
                            val selected = settings.dialPadBackground == preset.id
                            val swatch = dialPadPalette(preset.id, systemDark, accent)
                            val dockSwatch = dockPalette(preset.id, systemDark, accent)
                            Column(
                                modifier = Modifier
                                    .width(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) accent.copy(alpha = 0.10f)
                                        else MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        vm.updateSettings { it.copy(dialPadBackground = preset.id) }
                                    }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (settings.dialPadLook == "dock")
                                                Brush.verticalGradient(listOf(dockSwatch.pageTop, dockSwatch.pageBottom))
                                            else Brush.verticalGradient(listOf(swatch.top, swatch.bottom))
                                        )
                                        .border(1.dp, swatch.cardBorder, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (settings.dialPadLook == "dock") {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 20.dp, height = 15.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(dockSwatch.panel)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    preset.label,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    if (settings.dialPadLook == "classic") {
                        // ---- Shape ------------------------------------------------
                        SheetTitle("Key shape")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("circle", "rounded", "square").forEach { id ->
                                val selected = settings.dialPadShape == id
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) accent.copy(alpha = 0.10f)
                                            else MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            vm.updateSettings { it.copy(dialPadShape = id) }
                                        }
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(dialPadShapeFor(id, 22f, corner.roundToInt()))
                                            .background(if (selected) accent else MaterialTheme.colorScheme.surfaceContainerHighest)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        dialPadShapeLabel(id),
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // ---- Key style ---------------------------------------------
                        SheetTitle("Key style")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            listOf("elevated" to "Elevated", "tonal" to "Tonal", "outline" to "Outline", "glass" to "Glass").forEach { (id, label) ->
                                val selected = settings.dialPadKeyStyle == id
                                val visual = dialPadKeyVisual(id, palette.dark)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) accent.copy(alpha = 0.10f)
                                            else MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            vm.updateSettings { it.copy(dialPadKeyStyle = id) }
                                        }
                                        .padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .shadow(visual.shadowElevation, RoundedCornerShape(7.dp), clip = false)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(visual.keyColor)
                                            .then(
                                                if (visual.borderColor != null)
                                                    Modifier.border(1.dp, visual.borderColor, RoundedCornerShape(7.dp))
                                                else Modifier
                                            )
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        label,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            "Key shape, key style and corner roundness are used by the Classic look. Switch Look to Classic to edit them here, or open All settings.",
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }

                    // ---- Digit font --------------------------------------------
                    SheetTitle("Digit font")
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        val fontOptions = listOf("inter", "regular", "bold", "mono", "serif", "sans", "pixel")
                        fontOptions.chunked(3).forEach { rowOptions ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                rowOptions.forEach { id ->
                                    val selected = settings.dialPadFont == id
                                    val (family, weight) = dialPadDigitFont(id)
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(
                                                if (selected) accent.copy(alpha = 0.10f)
                                                else MaterialTheme.colorScheme.surfaceContainerLow
                                            )
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                                shape = RoundedCornerShape(13.dp)
                                            )
                                            .clickable {
                                                vm.updateSettings { it.copy(dialPadFont = id) }
                                            }
                                            .padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "123",
                                            fontSize = 13.sp,
                                            fontFamily = family,
                                            fontWeight = weight,
                                            color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            dialPadFontLabel(id),
                                            fontSize = 10.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                                repeat(3 - rowOptions.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // ---- Switches ----------------------------------------------
                    SheetTitle("Keys & feedback")
                    SheetSwitch(
                        title = "Show number card",
                        checked = settings.dialPadShowNumberCard,
                        onCheckedChange = { value -> vm.updateSettings { it.copy(dialPadShowNumberCard = value) } }
                    )
                    SheetSwitch(
                        title = "Show suggestion row",
                        checked = settings.dialPadShowSuggestion,
                        onCheckedChange = { value -> vm.updateSettings { it.copy(dialPadShowSuggestion = value) } }
                    )
                    SheetSwitch(
                        title = "Show letters (ABC)",
                        checked = settings.dialPadShowLetters,
                        onCheckedChange = { value -> vm.updateSettings { it.copy(dialPadShowLetters = value) } }
                    )
                    SheetSwitch(
                        title = "Key press vibration",
                        checked = settings.dialPadHaptic,
                        onCheckedChange = { value -> vm.updateSettings { it.copy(dialPadHaptic = value) } }
                    )
                    SheetSwitch(
                        title = "Dial pad tone",
                        checked = vm.uiPrefs.dialPadTone,
                        onCheckedChange = { value -> vm.updateUiPrefs { it.copy(dialPadTone = value) } }
                    )

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            vm.updateSettings {
                                it.copy(
                                    dialPadLook = "dock",
                                    dialPadKeySize = 68,
                                    dialPadDigitSize = 24,
                                    dialPadLetterSize = 10,
                                    dialPadGap = 8,
                                    dialPadColumnGap = 8,
                                    dialPadSidePadding = 20,
                                    dialPadTopPadding = 8,
                                    dialPadBottomPadding = 8,
                                    dialPadCorner = 30,
                                    dialPadShape = "rounded",
                                    dialPadKeyStyle = "elevated",
                                    dialPadBackground = "auto",
                                    dialPadFont = "pixel",
                                    dialPadShowLetters = false,
                                    dialPadHaptic = true,
                                    dialPadShowNumberCard = true,
                                    dialPadShowSuggestion = false,
                                    dialPadVerticalPosition = 100
                                )
                            }
                            vm.updateUiPrefs { it.copy(dialPadTone = true) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            painterResource(R.drawable.autorenew_fill),
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Reset dial pad to defaults")
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
    )
}

@Composable
private fun SheetSlider(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit,
    onFinished: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                valueText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = onFinished,
            valueRange = range,
            steps = steps,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SheetSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
