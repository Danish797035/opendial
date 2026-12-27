package com.danish.opendial.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.ui.components.SwitchRow
import com.danish.opendial.ui.components.TopBar
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val ShapeIds = listOf("circle", "rounded", "square")
private val KeyStyleIds = DialPadKeyStyles
private val FontIds = listOf("inter", "regular", "bold", "mono", "serif", "sans", "pixel")

/**
 * Dial pad settings: every dial pad control lives on this one page, grouped into
 * Look, Background, Size, Spacing, Padding, Position, Key shape/style, Font,
 * Keys & feedback and Reset. [focusSection] deep-links from Settings search and
 * scrolls to the matching group.
 */
@Composable
fun DialPadSettingsScreen(
    vm: DialerViewModel,
    onBack: () -> Unit,
    focusSection: String? = null
) {
    val settings = vm.custom.settings
    val accent = MaterialTheme.colorScheme.primary
    val systemDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val palette = dialPadPalette(settings.dialPadBackground, systemDark, accent)
    val dark = palette.dark
    val previewDigit = palette.digit
    val previewLetter = palette.letter
    val isDock = settings.dialPadLook == "dock"

    // Local slider values update the live preview immediately; settings save on release.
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

    val previewShape: Shape = dialPadShapeFor(settings.dialPadShape, keySize, corner.roundToInt())
    val previewVisual = dialPadKeyVisual(settings.dialPadKeyStyle, dark, palette)
    val (previewDigitFont, previewDigitWeight) = dialPadDigitFont(settings.dialPadFont)
    // Live preview settings include in-progress slider values (before release saves them).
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

    // Deep-link scrolling: remember each group's offset inside the scroll column,
    // scroll to the requested group and briefly highlight it.
    val scrollState = rememberScrollState()
    val sectionOffsets = remember { mutableStateMapOf<String, Float>() }
    var highlighted by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(focusSection) {
        val key = focusSection ?: return@LaunchedEffect
        highlighted = key
        delay(140)
        val target = sectionOffsets[key]
        if (target != null) {
            scrollState.animateScrollTo((target - 16f).toInt().coerceAtLeast(0))
        }
        delay(1800)
        highlighted = null
    }

    fun sectionModifier(key: String): Modifier = Modifier
        .fillMaxWidth()
        .onGloballyPositioned { sectionOffsets[key] = it.positionInParent().y }
        .then(
            if (highlighted == key) {
                Modifier.background(accent.copy(alpha = 0.07f), RoundedCornerShape(20.dp))
            } else {
                Modifier
            }
        )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Dial pad", onBack = onBack)

        // ---- Sticky live preview: stays on screen while controls are adjusted ----
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .height(202.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
        ) {
            if (isDock) {
                DialPadDockPreview(
                    settings = previewSettings,
                    systemDark = systemDark,
                    accent = accent,
                    modifier = Modifier.fillMaxSize(),
                    showOperator = vm.uiPrefs.showOperator,
                    operatorName = operatorLabel
                )
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(palette.top, palette.bottom)))
                ) {
                    val availW = (maxWidth.value - 28f).coerceAtLeast(120f)
                    val baseW = 3f * keySize + 2f * columnGap + 2f * sidePad
                    val fixedTop = 18f + (if (previewSettings.dialPadShowNumberCard) 24f else 0f) +
                        (if (previewSettings.dialPadShowSuggestion) 18f else 0f) + 12f
                    val availH = (maxHeight.value - fixedTop).coerceAtLeast(60f)
                    val baseH = 2f * keySize + rowGap + topPad + bottomPad
                    val scale = minOf(0.78f, availW / baseW.coerceAtLeast(1f), availH / baseH.coerceAtLeast(1f))
                        .coerceIn(0.26f, 0.78f)
                    val pKey = (keySize * scale).dp
                    val pDigit = (digitSize * scale).roundToInt().coerceAtLeast(9)
                    val pLetter = (letterSize * scale).roundToInt().coerceAtLeast(7)
                    val pRowGap = (rowGap * scale).dp
                    val pColGap = (columnGap * scale).dp
                    val pSide = (sidePad * scale).dp
                    val pTop = (topPad * scale * 0.6f).dp
                    val pBottom = (bottomPad * scale * 0.6f).dp
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Live preview · Classic",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.subtle
                        )
                        Spacer(Modifier.height((verticalPos / 100f * 8f).dp))
                        if (previewSettings.dialPadShowNumberCard) {
                            Text(
                                "123",
                                fontSize = (24f * scale).coerceIn(12f, 21f).sp,
                                lineHeight = (28f * scale).coerceIn(14f, 24f).sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = previewDigitFont,
                                color = previewDigit
                            )
                        }
                        if (previewSettings.dialPadShowSuggestion) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painterResource(R.drawable.ic_shield),
                                    contentDescription = null,
                                    tint = palette.subtle,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Offline calling · no internet needed",
                                    fontSize = 8.5.sp,
                                    color = palette.subtle,
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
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
                                                digitColor = previewDigit,
                                                letterColor = previewLetter,
                                                accentColor = accent,
                                                keyColor = previewVisual.keyColor,
                                                size = pKey,
                                                digitSize = pDigit,
                                                shape = previewShape,
                                                showLetters = previewSettings.dialPadShowLetters,
                                                haptic = false,
                                                letterSize = pLetter,
                                                borderColor = previewVisual.borderColor,
                                                digitFontFamily = previewDigitFont,
                                                digitFontWeight = previewDigitWeight,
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
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(bottom = 28.dp)
        ) {
            // ---- Look --------------------------------------------------------
            Column(sectionModifier("look")) {
                SectionTitle("Look")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DialPadLooks.forEach { id ->
                        val selected = settings.dialPadLook == id
                        val dock = id == "dock"
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable {
                                    vm.updateSettings { it.copy(dialPadLook = id) }
                                }
                                .padding(vertical = 12.dp, horizontal = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Tiny schematic of each look.
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (dock) Color(0xFF0B0C0E)
                                        else MaterialTheme.colorScheme.surfaceContainerHighest
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (dock) {
                                    Column(
                                        modifier = Modifier
                                            .padding(top = 8.dp)
                                            .width(74.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(Color(0xFF1C1C1E))
                                            .padding(vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(18.dp)
                                                .height(2.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(Color.White.copy(alpha = 0.55f))
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        repeat(2) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                                repeat(3) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(4.dp)
                                                            .clip(RoundedCornerShape(50))
                                                            .background(Color.White.copy(alpha = 0.85f))
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(3.dp))
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .size(16.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(Color(0xFF22B24C))
                                    )
                                } else {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        repeat(2) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                repeat(3) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(11.dp)
                                                            .clip(RoundedCornerShape(50))
                                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.75f))
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                dialPadLookLabel(id),
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (dock) "Compact Material popup with green call button"
                                else "Compact grid popup with custom keys and style",
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // ---- Background --------------------------------------------------
            Column(sectionModifier("background")) {
                SectionTitle("Background")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DialPadBgPresets.forEach { preset ->
                        val selected = settings.dialPadBackground == preset.id
                        val swatch = dialPadPalette(preset.id, systemDark, accent)
                        val dockSwatch = dockPalette(preset.id, systemDark, accent)
                        Column(
                            modifier = Modifier
                                .width(74.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    vm.updateSettings { it.copy(dialPadBackground = preset.id) }
                                }
                                .padding(vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isDock) Brush.verticalGradient(listOf(dockSwatch.pageTop, dockSwatch.pageBottom))
                                        else Brush.verticalGradient(listOf(swatch.top, swatch.bottom))
                                    )
                                    .border(1.dp, swatch.cardBorder, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isDock) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 24.dp, height = 18.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(dockSwatch.panel)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                preset.label,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // ---- Size --------------------------------------------------------
            Column(sectionModifier("size")) {
                SectionTitle("Size")
                DialPadSizePresetRow(
                    settings = settings,
                    accent = accent,
                    unselectedColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    onSelect = { preset ->
                        keySize = preset.keySize.toFloat()
                        digitSize = preset.digitSize.toFloat()
                        letterSize = preset.letterSize.toFloat()
                        rowGap = preset.rowGap.toFloat()
                        columnGap = preset.columnGap.toFloat()
                        sidePad = preset.sidePad.toFloat()
                        topPad = preset.topPad.toFloat()
                        bottomPad = preset.bottomPad.toFloat()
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
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                SectionCard(title = "Fine tune size") {
                    SliderSetting(
                        title = "Key size",
                        valueText = "${keySize.roundToInt()} dp",
                        value = keySize,
                        range = 28f..92f,
                        steps = 63,
                        onValueChange = { keySize = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadKeySize = keySize.roundToInt()) } }
                    )
                    SliderSetting(
                        title = "Digit size",
                        valueText = "${digitSize.roundToInt()} sp",
                        value = digitSize,
                        range = 12f..40f,
                        steps = 27,
                        onValueChange = { digitSize = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadDigitSize = digitSize.roundToInt()) } }
                    )
                    SliderSetting(
                        title = "Letters size",
                        valueText = "${letterSize.roundToInt()} sp",
                        value = letterSize,
                        range = 6f..18f,
                        steps = 11,
                        onValueChange = { letterSize = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadLetterSize = letterSize.roundToInt()) } }
                    )
                }
            }

            // ---- Spacing -----------------------------------------------------
            Column(sectionModifier("spacing")) {
                SectionCard(title = "Spacing between keys") {
                    SliderSetting(
                        title = "Row spacing",
                        valueText = "${rowGap.roundToInt()} dp",
                        value = rowGap,
                        range = 0f..24f,
                        steps = 23,
                        onValueChange = { rowGap = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadGap = rowGap.roundToInt()) } }
                    )
                    SliderSetting(
                        title = "Column spacing",
                        valueText = "${columnGap.roundToInt()} dp",
                        value = columnGap,
                        range = 0f..24f,
                        steps = 23,
                        onValueChange = { columnGap = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadColumnGap = columnGap.roundToInt()) } }
                    )
                }
            }

            // ---- Padding -----------------------------------------------------
            Column(sectionModifier("padding")) {
                SectionCard(title = "Padding around the keypad") {
                    SliderSetting(
                        title = "Left / right padding",
                        valueText = "${sidePad.roundToInt()} dp",
                        value = sidePad,
                        range = 0f..40f,
                        steps = 39,
                        onValueChange = { sidePad = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadSidePadding = sidePad.roundToInt()) } }
                    )
                    SliderSetting(
                        title = "Top padding",
                        valueText = "${topPad.roundToInt()} dp",
                        value = topPad,
                        range = 0f..40f,
                        steps = 39,
                        onValueChange = { topPad = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadTopPadding = topPad.roundToInt()) } }
                    )
                    SliderSetting(
                        title = "Bottom padding",
                        valueText = "${bottomPad.roundToInt()} dp",
                        value = bottomPad,
                        range = 0f..40f,
                        steps = 39,
                        onValueChange = { bottomPad = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadBottomPadding = bottomPad.roundToInt()) } }
                    )
                }
            }

            // ---- Position (top -> bottom) ------------------------------------
            Column(sectionModifier("position")) {
                SectionCard(title = "Position on screen") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DialPadVerticalPresets.forEach { (label, value) ->
                            val selected = settings.dialPadVerticalPosition == value
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        verticalPos = value.toFloat()
                                        vm.updateSettings { it.copy(dialPadVerticalPosition = value) }
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    SliderSetting(
                        title = "Vertical position (top → bottom)",
                        valueText = "${verticalPos.roundToInt()}%",
                        value = verticalPos,
                        range = 0f..100f,
                        steps = 19,
                        onValueChange = { verticalPos = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadVerticalPosition = verticalPos.roundToInt()) } }
                    )
                    Text(
                        "Tip: the dial pad opens as a compact Material popup over Home — tap anywhere outside it to close it, and the pad never moves when dragged. Drag the top handle of the popup up or down to resize the keys (28–92 dp; drag up to grow, drag down to shrink); the size is saved automatically when you let go. Use this slider or the presets above to place the popup vertically: 0% keeps it near the top, 100% keeps it at the bottom. If the pad is taller than the available space it scrolls inside the popup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
                    )
                }
            }

            // ---- Key shape (both looks) ---------------------------------------
            Column(sectionModifier("shape")) {
                SectionTitle("Key shape")
                Text(
                    "Applies to both Dock and Classic looks — Circle, Rounded or Square keys with adjustable corner roundness.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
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
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                )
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
                                    .clip(dialPadShapeFor(id, 40f, corner.roundToInt()))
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
                Spacer(Modifier.height(8.dp))
                SectionCard(title = "Corner roundness") {
                    SliderSetting(
                        title = "Corner roundness",
                        valueText = "${corner.roundToInt()}%",
                        value = corner,
                        range = 8f..50f,
                        steps = 20,
                        onValueChange = { corner = it },
                        onFinished = { vm.updateSettings { it.copy(dialPadCorner = corner.roundToInt()) } }
                    )
                }
            }

            // ---- Key style (both looks) --------------------------------------
            Column(sectionModifier("style")) {
                SectionTitle("Key style")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeyStyleIds.chunked(3).forEach { rowIds ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowIds.forEach { id ->
                                val selected = settings.dialPadKeyStyle == id
                                val visual = dialPadKeyVisual(id, dark, palette)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                            else MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable {
                                            vm.updateSettings { it.copy(dialPadKeyStyle = id) }
                                        }
                                        .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .shadow(visual.shadowElevation, RoundedCornerShape(11.dp), clip = false)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(
                                                if (id == "borderless") palette.cardBorder.copy(alpha = 0.35f)
                                                else visual.keyColor
                                            )
                                            .then(
                                                if (visual.borderColor != null)
                                                    Modifier.border(1.dp, visual.borderColor, RoundedCornerShape(11.dp))
                                                else Modifier
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "5",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = previewDigit
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        dialPadKeyStyleLabel(id),
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                            repeat(3 - rowIds.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // ---- Digit font ---------------------------------------------------
            Column(sectionModifier("font")) {
                SectionTitle("Digit font")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FontIds.chunked(3).forEach { rowOptions ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowOptions.forEach { id ->
                                val selected = settings.dialPadFont == id
                                val (family, weight) = dialPadDigitFont(id)
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                            else MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            vm.updateSettings { it.copy(dialPadFont = id) }
                                        }
                                        .padding(vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "123",
                                        fontSize = 15.sp,
                                        fontFamily = family,
                                        fontWeight = weight,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        dialPadFontLabel(id),
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface,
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
            }

            // ---- Switches ----------------------------------------------------
            Column(sectionModifier("feedback")) {
                SectionTitle("Keys & feedback")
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
                    subtitle = "Show operator and SIM name on the dial pad",
                    iconRes = R.drawable.info_fill,
                    checked = vm.uiPrefs.showOperator,
                    onCheckedChange = { value ->
                        vm.updateUiPrefs { it.copy(showOperator = value) }
                    }
                )
                SwitchRow(
                    title = "Show number row",
                    subtitle = "Show the number, copy and backspace row above the keys",
                    iconRes = R.drawable.ic_style,
                    checked = settings.dialPadShowNumberCard,
                    onCheckedChange = { value ->
                        vm.updateSettings { it.copy(dialPadShowNumberCard = value) }
                    }
                )
                SwitchRow(
                    title = "Show suggestion row",
                    subtitle = "Show contact suggestion, add-to-contacts or offline note under the number row",
                    iconRes = R.drawable.ic_shield,
                    checked = settings.dialPadShowSuggestion,
                    onCheckedChange = { value ->
                        vm.updateSettings { it.copy(dialPadShowSuggestion = value) }
                    }
                )
            }

            // ---- Reset -------------------------------------------------------
            Column(sectionModifier("reset")) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.padding(horizontal = 16.dp)) {
                    OutlinedButton(
                        onClick = {
                            vm.updateSettings {
                                it.copy(
                                    dialPadLook = "dock",
                                    dialPadKeySize = 56,
                                    dialPadDigitSize = 22,
                                    dialPadLetterSize = 9,
                                    dialPadGap = 6,
                                    dialPadColumnGap = 6,
                                    dialPadSidePadding = 16,
                                    dialPadTopPadding = 4,
                                    dialPadBottomPadding = 4,
                                    dialPadCorner = 34,
                                    dialPadShape = "rounded",
                                    dialPadKeyStyle = "tonal",
                                    dialPadBackground = "auto",
                                    dialPadFont = "inter",
                                    dialPadShowLetters = false,
                                    dialPadHaptic = true,
                                    dialPadShowNumberCard = true,
                                    dialPadShowSuggestion = false,
                                    dialPadVerticalPosition = 100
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
                    "Look, background preset, Mini–XL presets, key size (28–92 dp), digit & letter size, corner roundness, row/column spacing, padding on all four sides, vertical position (top to bottom), key shape and style (both looks), digit font and the feedback switches apply to the Dial pad immediately and are saved in backups. The popup stays compact on phones; keys shrink automatically only if a very large size or padding would not fit the popup width.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp)
    )
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        SectionTitle(title)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SliderSetting(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit
) {
    Column(Modifier.padding(top = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onFinished,
            valueRange = range,
            steps = steps,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
