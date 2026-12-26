package com.danish.opendial.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.data.AppCustomSettings
import com.danish.opendial.data.ContactItem
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.util.DialPadResize
import com.danish.opendial.util.PhoneUtils
import kotlin.math.roundToInt

/**
 * Dock look: a single rounded panel with the typed number, a red backspace, borderless
 * digits and a green circular call button sitting in a curved notch at the bottom.
 * The panel can be dragged up / down to change its saved vertical position.
 */
@Composable
fun DialPadDockScreen(
    vm: DialerViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenContacts: () -> Unit
) {
    val context = LocalContext.current
    val tone = remember {
        try {
            ToneGenerator(AudioManager.STREAM_DTMF, 70)
        } catch (_: Exception) {
            null
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            try {
                tone?.release()
            } catch (_: Exception) {
            }
        }
    }

    fun playTone(key: String) {
        if (!vm.uiPrefs.dialPadTone) return
        val code = when (key) {
            "0" -> ToneGenerator.TONE_DTMF_0
            "1" -> ToneGenerator.TONE_DTMF_1
            "2" -> ToneGenerator.TONE_DTMF_2
            "3" -> ToneGenerator.TONE_DTMF_3
            "4" -> ToneGenerator.TONE_DTMF_4
            "5" -> ToneGenerator.TONE_DTMF_5
            "6" -> ToneGenerator.TONE_DTMF_6
            "7" -> ToneGenerator.TONE_DTMF_7
            "8" -> ToneGenerator.TONE_DTMF_8
            "9" -> ToneGenerator.TONE_DTMF_9
            "*" -> ToneGenerator.TONE_DTMF_S
            "#" -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        try {
            tone?.startTone(code, 120)
        } catch (_: Exception) {
        }
    }

    val draft = vm.dialDraft
    val normalizedDraft = PhoneUtils.normalize(draft)
    val matched = remember(draft, vm.contacts) {
        if (normalizedDraft.length < 3) null
        else vm.contacts.firstOrNull { it.normalized == normalizedDraft }
            ?: vm.contacts.firstOrNull { it.normalized.endsWith(normalizedDraft) || it.normalized.contains(normalizedDraft) }
    }

    fun dialVoicemail() {
        val saved = vm.custom.settings.voicemailNumber
        val system = try {
            @Suppress("DEPRECATION")
            context.getSystemService(android.telephony.TelephonyManager::class.java)?.voiceMailNumber
        } catch (_: Exception) {
            null
        }
        val target = saved.ifBlank { system.orEmpty() }
        if (target.isBlank()) {
            Toast.makeText(context, "Set a voicemail number in After Call Options", Toast.LENGTH_LONG).show()
        } else {
            PhoneUtils.call(context, target)
            onBack()
        }
    }

    fun press(key: String) {
        if (vm.dialDraft.length >= 40) return
        vm.dialDraft = vm.dialDraft + key
        playTone(key)
    }

    fun copyNumber() {
        if (draft.isBlank()) return
        try {
            val cm = context.getSystemService(ClipboardManager::class.java)
            cm?.setPrimaryClip(ClipData.newPlainText("Phone number", draft))
            Toast.makeText(context, "Number copied", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
        }
    }

    fun callDraft() {
        val number = draft.trim()
        if (number.isNotEmpty()) {
            PhoneUtils.call(context, number)
            vm.dialDraft = ""
            onBack()
        }
    }

    val settings = vm.custom.settings
    val systemDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accent = MaterialTheme.colorScheme.primary
    val palette = dockPalette(settings.dialPadBackground, systemDark, accent)
    val (digitFontFamily, digitFontWeight) = dialPadDigitFont(settings.dialPadFont)
    val baseKeySize = settings.dialPadKeySize.coerceIn(44, 92)
    val baseDigitSize = settings.dialPadDigitSize.coerceIn(16, 40)
    val baseLetterSize = settings.dialPadLetterSize.coerceIn(8, 18)
    // Local resize overrides update on every drag frame; settings are saved once on release.
    var resizeKey by remember { mutableStateOf<Float?>(null) }
    var resizeDigit by remember { mutableStateOf<Float?>(null) }
    var resizeLetter by remember { mutableStateOf<Float?>(null) }
    var resizing by remember { mutableStateOf(false) }
    val keySize = (resizeKey ?: baseKeySize.toFloat()).roundToInt().coerceIn(44, 92)
    val digitSize = (resizeDigit ?: baseDigitSize.toFloat()).roundToInt().coerceIn(16, 40)
    val letterSize = (resizeLetter ?: baseLetterSize.toFloat()).roundToInt().coerceIn(8, 18)
    val rowGap = settings.dialPadGap.coerceIn(2, 24)
    val columnGap = settings.dialPadColumnGap.coerceIn(2, 24)
    val sidePad = settings.dialPadSidePadding.coerceIn(0, 40)
    val topPad = settings.dialPadTopPadding.coerceIn(0, 40)
    val bottomPad = settings.dialPadBottomPadding.coerceIn(0, 40)
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val effectiveKeySize = keySize.coerceAtMost(
        ((screenWidthDp - 32 - sidePad * 2 - columnGap * 2) / 3).coerceAtLeast(40)
    )
    val callEnabled = draft.isNotBlank()
    var showCustomize by remember { mutableStateOf(false) }
    BackHandler(enabled = showCustomize) { showCustomize = false }

    val operatorName = if (!vm.uiPrefs.showOperator) "" else remember {
        try {
            val tm = context.getSystemService(android.telephony.TelephonyManager::class.java)
            tm?.networkOperatorName.orEmpty().ifBlank { tm?.simOperatorName.orEmpty() }
        } catch (_: Exception) {
            ""
        }
    }

    // Drag-to-position state. While dragging, only local state changes; the final
    // percentage is persisted once on release so every drag pixel stays cheap.
    var dragPosition by remember(settings.dialPadVerticalPosition) {
        mutableStateOf(settings.dialPadVerticalPosition.coerceIn(0, 100).toFloat())
    }
    val currentPosition by rememberUpdatedState(dragPosition)
    var dragging by remember { mutableStateOf(false) }
    var viewportHeightPx by remember { mutableStateOf(0) }
    var contentHeightPx by remember { mutableStateOf(0) }
    val localDensity = LocalDensity.current
    val freePx = (viewportHeightPx - contentHeightPx).coerceAtLeast(0)
    val canDrag = freePx > 0
    val extraTop = if (canDrag) {
        with(localDensity) { freePx.toDp() } * (dragPosition.coerceIn(0f, 100f) / 100f)
    } else {
        0.dp
    }
    val savePosition: (Int) -> Unit = { percent ->
        vm.updateSettings { it.copy(dialPadVerticalPosition = percent.coerceIn(0, 100)) }
    }
    val dragModifier = if (canDrag) {
        Modifier.pointerInput(canDrag, freePx) {
            var startPercent = 0f
            var accumulated = 0f
            var lastPercent = 0f
            detectVerticalDragGestures(
                onDragStart = {
                    startPercent = currentPosition
                    accumulated = 0f
                    lastPercent = startPercent
                    dragging = true
                },
                onDragCancel = {
                    dragging = false
                    val snapped = lastPercent.roundToInt().coerceIn(0, 100)
                    dragPosition = snapped.toFloat()
                    savePosition(snapped)
                },
                onDragEnd = {
                    dragging = false
                    val snapped = lastPercent.roundToInt().coerceIn(0, 100)
                    dragPosition = snapped.toFloat()
                    savePosition(snapped)
                },
                onVerticalDrag = { change, dragAmount ->
                    change.consume()
                    accumulated += dragAmount
                    lastPercent = (startPercent + accumulated / freePx * 100f).coerceIn(0f, 100f)
                    dragPosition = lastPercent
                }
            )
        }
    } else {
        Modifier
    }

    // Drag the top handle of the Dock panel up to grow the dial pad, down to shrink it.
    // Key, digit and letter sizes scale together and are saved once on release.
    val currentKeySize by rememberUpdatedState(baseKeySize)
    val currentDigitSize by rememberUpdatedState(baseDigitSize)
    val currentLetterSize by rememberUpdatedState(baseLetterSize)
    fun commitResize() {
        resizing = false
        val k = (resizeKey ?: currentKeySize.toFloat()).roundToInt().coerceIn(44, 92)
        val d = (resizeDigit ?: currentDigitSize.toFloat()).roundToInt().coerceIn(16, 40)
        val l = (resizeLetter ?: currentLetterSize.toFloat()).roundToInt().coerceIn(8, 18)
        vm.updateSettings { it.copy(dialPadKeySize = k, dialPadDigitSize = d, dialPadLetterSize = l) }
        resizeKey = null
        resizeDigit = null
        resizeLetter = null
    }
    val resizeModifier = Modifier.pointerInput(Unit) {
        var startKey = 68
        var startDigit = 24
        var startLetter = 10
        var accumulatedPx = 0f
        detectVerticalDragGestures(
            onDragStart = {
                startKey = currentKeySize
                startDigit = currentDigitSize
                startLetter = currentLetterSize
                accumulatedPx = 0f
                resizing = true
                resizeKey = startKey.toFloat()
                resizeDigit = startDigit.toFloat()
                resizeLetter = startLetter.toFloat()
            },
            onDragCancel = { commitResize() },
            onDragEnd = { commitResize() },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                accumulatedPx += dragAmount
                val sizes = DialPadResize.resize(startKey, startDigit, startLetter, accumulatedPx / density)
                resizeKey = sizes.keySize.toFloat()
                resizeDigit = sizes.digitSize.toFloat()
                resizeLetter = sizes.letterSize.toFloat()
            }
        )
    }

    // Transparent backdrop: Home (Recents / Contacts) stays visible behind the dial pad.
    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // ---- Header ------------------------------------------------------
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(palette.panel.copy(alpha = 0.95f))
                    .border(1.dp, palette.panelBorder, RoundedCornerShape(28.dp))
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundIconSurface(
                    icon = R.drawable.ic_arrow_back,
                    desc = "Back",
                    bg = Color.Transparent,
                    tint = palette.subtle,
                    border = Color.Transparent,
                    shadowDp = 0.dp,
                    onClick = onBack
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Dial Pad",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.digit,
                    letterSpacing = (-0.3).sp
                )
                Spacer(Modifier.weight(1f))
                RoundIconSurface(
                    icon = R.drawable.ic_style,
                    desc = "Customize dial pad",
                    bg = Color.Transparent,
                    tint = palette.subtle,
                    border = Color.Transparent,
                    shadowDp = 0.dp,
                    onClick = { showCustomize = true }
                )
                Spacer(Modifier.width(4.dp))
                RoundIconSurface(
                    icon = if (callEnabled) R.drawable.ic_person_add else R.drawable.ic_contacts,
                    desc = if (callEnabled) "Add to contacts" else "Contacts",
                    bg = Color.Transparent,
                    tint = palette.subtle,
                    border = Color.Transparent,
                    shadowDp = 0.dp,
                    onClick = {
                        if (callEnabled) PhoneUtils.addToContacts(context, draft) else onOpenContacts()
                    }
                )
                Spacer(Modifier.width(4.dp))
                RoundIconSurface(
                    icon = R.drawable.ic_settings,
                    desc = "Dial pad settings",
                    bg = Color.Transparent,
                    tint = palette.subtle,
                    border = Color.Transparent,
                    shadowDp = 0.dp,
                    onClick = onOpenSettings
                )
            }

            // ---- Draggable middle: dock panel ---------------------------------
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { viewportHeightPx = it.height }
            ) {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState, enabled = !canDrag)
                        .then(dragModifier)
                ) {
                    Spacer(Modifier.height(6.dp + extraTop))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 42.dp)
                            .onSizeChanged { contentHeightPx = it.height }
                    ) {
                        val panelShape = remember { DockPadShape(cornerDp = 32f, notchRadiusDp = 54f) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(panelShape)
                                .background(palette.panel)
                                .border(1.dp, palette.panelBorder, panelShape)
                                .padding(top = 4.dp)
                        ) {
                            // Top handle: drag up to grow the pad, drag down to shrink it.
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(30.dp)
                                    .then(resizeModifier),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(44.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(palette.subtle.copy(alpha = 0.45f))
                                )
                            }
                            if (operatorName.isNotBlank()) {
                                Text(
                                    operatorName,
                                    fontSize = 11.sp,
                                    color = palette.subtle,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))

                            if (settings.dialPadShowNumberCard) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { copyNumber() },
                                        enabled = draft.isNotBlank(),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            painterResource(R.drawable.ic_content_copy_fill),
                                            contentDescription = "Copy number",
                                            tint = if (draft.isNotBlank()) palette.digit.copy(alpha = 0.7f)
                                            else palette.subtle.copy(alpha = 0.32f),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (draft.isEmpty()) {
                                            Text(
                                                "Enter a number",
                                                fontSize = 20.sp,
                                                fontFamily = digitFontFamily,
                                                fontWeight = digitFontWeight,
                                                color = palette.subtle.copy(alpha = 0.62f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else {
                                            val numberSize = when {
                                                draft.length > 16 -> 20.sp
                                                draft.length > 12 -> 24.sp
                                                else -> (digitSize + 5).coerceIn(26, 34).sp
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = draft,
                                                    fontSize = numberSize,
                                                    lineHeight = (numberSize.value + 4).sp,
                                                    fontWeight = digitFontWeight,
                                                    fontFamily = digitFontFamily,
                                                    color = palette.digit,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(Modifier.width(2.dp))
                                                BlinkingCursor(color = palette.digit, height = 28.dp)
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { if (vm.dialDraft.isNotEmpty()) vm.dialDraft = vm.dialDraft.dropLast(1) },
                                        enabled = draft.isNotEmpty(),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            painterResource(R.drawable.ic_round_backspace_24),
                                            contentDescription = "Delete digit",
                                            tint = if (draft.isNotEmpty()) palette.backspace
                                            else palette.subtle.copy(alpha = 0.32f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            } else if (draft.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 18.dp, end = 8.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = draft,
                                            fontSize = 26.sp,
                                            lineHeight = 32.sp,
                                            fontWeight = digitFontWeight,
                                            fontFamily = digitFontFamily,
                                            color = palette.digit,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        BlinkingCursor(color = palette.digit, height = 26.dp)
                                    }
                                    IconButton(
                                        onClick = { if (vm.dialDraft.isNotEmpty()) vm.dialDraft = vm.dialDraft.dropLast(1) },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            painterResource(R.drawable.ic_round_backspace_24),
                                            contentDescription = "Delete digit",
                                            tint = palette.backspace,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                            }

                            if (settings.dialPadShowSuggestion) {
                                DialPadSuggestionRow(
                                    matched = matched,
                                    draft = draft,
                                    digitColor = palette.digit,
                                    subtleText = palette.subtle,
                                    accent = palette.callEnabled,
                                    onCallMatched = {
                                        val number = matched?.number ?: return@DialPadSuggestionRow
                                        PhoneUtils.call(context, number)
                                        vm.dialDraft = ""
                                        onBack()
                                    },
                                    onAddContact = { PhoneUtils.addToContacts(context, draft) },
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                                )
                            }

                            Spacer(Modifier.height(4.dp))
                            val keys = listOf(
                                Triple("1", "", "voicemail"),
                                Triple("2", "ABC", ""),
                                Triple("3", "DEF", ""),
                                Triple("4", "GHI", ""),
                                Triple("5", "JKL", ""),
                                Triple("6", "MNO", ""),
                                Triple("7", "PQRS", ""),
                                Triple("8", "TUV", ""),
                                Triple("9", "WXYZ", ""),
                                Triple("*", "", ""),
                                Triple("0", "", "plus"),
                                Triple("#", "", "")
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = sidePad.dp,
                                        end = sidePad.dp,
                                        top = topPad.dp,
                                        bottom = (46 + bottomPad).dp
                                    ),
                                verticalArrangement = Arrangement.spacedBy(rowGap.dp, Alignment.CenterVertically),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                keys.chunked(3).forEach { rowKeys ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(columnGap.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        rowKeys.forEach { (digit, letters, badge) ->
                                            DialpadKey(
                                                digit = digit,
                                                letters = letters,
                                                badge = badge,
                                                digitColor = palette.digit,
                                                letterColor = palette.letter,
                                                accentColor = palette.digit,
                                                keyColor = Color.Transparent,
                                                size = effectiveKeySize.dp,
                                                digitSize = digitSize,
                                                shape = RoundedCornerShape(50),
                                                showLetters = settings.dialPadShowLetters,
                                                haptic = settings.dialPadHaptic,
                                                letterSize = letterSize,
                                                borderColor = null,
                                                digitFontFamily = digitFontFamily,
                                                digitFontWeight = digitFontWeight,
                                                onClick = { press(digit) },
                                                onLongClick = {
                                                    when (digit) {
                                                        "0" -> press("+")
                                                        "1" -> dialVoicemail()
                                                        in "2".."9" -> {
                                                            val fav = vm.speedDial[digit.toInt()]
                                                            if (fav != null) {
                                                                PhoneUtils.call(context, fav.number)
                                                                onBack()
                                                            } else {
                                                                Toast.makeText(
                                                                    context,
                                                                    "No speed dial set on $digit. Long-press 2–9 on the keypad dials a favourite.",
                                                                    Toast.LENGTH_SHORT
                                                                ).show()
                                                            }
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Green circular call button sitting in the bottom notch.
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .offset(y = 34.dp)
                                .size(68.dp)
                                .shadow(if (callEnabled) 10.dp else 0.dp, CircleShape, clip = false)
                                .clip(CircleShape)
                                .background(if (callEnabled) palette.callEnabled else palette.callDisabled)
                                .clickable(enabled = callEnabled) { callDraft() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_call),
                                contentDescription = "Call",
                                tint = if (callEnabled) palette.callIcon else palette.callDisabledIcon,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                if (dragging || resizing) {
                    SurfaceBadge(
                        text = if (resizing) "Size $keySize dp" else "Position ${dragPosition.roundToInt()}%",
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }
        }

        if (showCustomize) {
            DialPadCustomizeSheet(
                vm = vm,
                systemDark = systemDark,
                onDismiss = { showCustomize = false },
                onOpenFullSettings = {
                    showCustomize = false
                    onOpenSettings()
                }
            )
        }
    }
}

@Composable
internal fun SurfaceBadge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/** Contact suggestion / add-to-contacts / offline hint row shared by both dial pad looks. */
@Composable
internal fun DialPadSuggestionRow(
    matched: ContactItem?,
    draft: String,
    digitColor: Color,
    subtleText: Color,
    accent: Color,
    onCallMatched: () -> Unit,
    onAddContact: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        when {
            matched != null -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onCallMatched)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContactAvatar(matched.name, matched.number, matched.contactId, 26.dp)
                        Spacer(Modifier.width(9.dp))
                        Text(
                            matched.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = digitColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            matched.number,
                            fontSize = 12.sp,
                            color = subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.13f))
                            .clickable(onClick = onCallMatched),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_call),
                            contentDescription = "Call ${matched.name}",
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            draft.isNotBlank() && draft.count { it.isDigit() } >= 3 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onAddContact)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.13f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_person_add),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.width(9.dp))
                    Text(
                        "Add to contacts",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = digitColor
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        draft,
                        fontSize = 12.sp,
                        color = subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            else -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(R.drawable.ic_shield),
                        contentDescription = null,
                        tint = subtleText,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Offline calling · no internet needed",
                        fontSize = 12.sp,
                        color = subtleText
                    )
                }
            }
        }
    }
}

/**
 * Scaled live preview of the Dock look used by Dial pad settings and the on-pad
 * Customize sheet. Every dial pad control is reflected: look-dependent panel,
 * background preset, operator row, number row, suggestion row, key/digit/letter
 * sizes, spacing, padding, vertical position, letters and digit font. When the
 * modifier has a bounded height the scale shrinks to fit so the preview stays
 * compact while controls below are adjusted.
 */
@Composable
fun DialPadDockPreview(
    settings: AppCustomSettings,
    systemDark: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    showOperator: Boolean = false,
    operatorName: String = ""
) {
    val palette = dockPalette(settings.dialPadBackground, systemDark, accent)
    val (fontFamily, fontWeight) = dialPadDigitFont(settings.dialPadFont)
    val keySize = settings.dialPadKeySize.coerceIn(44, 92).toFloat()
    val digitSize = settings.dialPadDigitSize.coerceIn(16, 40).toFloat()
    val letterSize = settings.dialPadLetterSize.coerceIn(8, 18).toFloat()
    val rowGap = settings.dialPadGap.coerceIn(2, 24).toFloat()
    val columnGap = settings.dialPadColumnGap.coerceIn(2, 24).toFloat()
    val sidePad = settings.dialPadSidePadding.coerceIn(0, 40).toFloat()
    val topPad = settings.dialPadTopPadding.coerceIn(0, 40).toFloat()
    val bottomPad = settings.dialPadBottomPadding.coerceIn(0, 40).toFloat()
    val verticalPos = settings.dialPadVerticalPosition.coerceIn(0, 100)
    val showNumber = settings.dialPadShowNumberCard
    val showSuggestion = settings.dialPadShowSuggestion
    val showOp = showOperator && operatorName.isNotBlank()
    val showLetters = settings.dialPadShowLetters

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(palette.pageTop, palette.pageBottom)))
    ) {
        val baseWidth = 3f * keySize + 2f * columnGap + 2f * sidePad
        val availableW = (maxWidth.value - 40f).coerceAtLeast(150f)
        val widthScale = (availableW / baseWidth.coerceAtLeast(1f)).coerceIn(0.28f, 0.78f)
        val fixedRows = (if (showOp) 16f else 0f) + (if (showNumber) 30f else 0f) + (if (showSuggestion) 24f else 0f)
        val fixedHeight = 52f + fixedRows
        val variableHeight = 2f * keySize + rowGap + topPad + bottomPad + 72f
        val heightScale = if (constraints.hasBoundedHeight) {
            ((maxHeight.value - fixedHeight) / variableHeight.coerceAtLeast(1f)).coerceIn(0.22f, 0.78f)
        } else {
            0.78f
        }
        val scale = minOf(widthScale, heightScale).coerceAtLeast(0.22f)

        val pKey = (keySize * scale).dp
        val pDigit = (digitSize * scale).roundToInt().coerceAtLeast(9).sp
        val pLetter = (letterSize * scale).roundToInt().coerceAtLeast(7).sp
        val pRowGap = (rowGap * scale).dp
        val pColGap = (columnGap * scale).dp
        val pSide = (sidePad * scale).dp
        val pTop = (topPad * scale * 0.65f).dp
        val pBottom = (22f + (40f + bottomPad) * scale).dp
        val buttonSize = (62f * scale).coerceAtLeast(22f).dp
        val buttonOverlap = (31f * scale).coerceAtLeast(11f).dp
        val shape = remember(scale) { DockPadShape(cornerDp = 26f, notchRadiusDp = 48f * scale) }
        val extraTop = (verticalPos / 100f * 12f).dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    top = 8.dp + extraTop,
                    bottom = 8.dp + buttonOverlap
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.panel)
                    .border(1.dp, palette.panelBorder, shape)
                    .padding(top = 5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(30.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.subtle.copy(alpha = 0.45f))
                )
                if (showOp) {
                    Text(
                        operatorName,
                        fontSize = 9.sp,
                        color = palette.subtle,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 3.dp, start = 10.dp, end = 10.dp)
                    )
                }
                if (showNumber) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(Modifier.width(26.dp))
                        Text(
                            "123",
                            fontSize = (24f * scale).coerceIn(13f, 21f).sp,
                            fontWeight = fontWeight,
                            fontFamily = fontFamily,
                            color = palette.digit,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            painterResource(R.drawable.ic_round_backspace_24),
                            contentDescription = "Backspace preview",
                            tint = palette.backspace,
                            modifier = Modifier.size((22f * scale).coerceAtLeast(14f).dp)
                        )
                    }
                }
                if (showSuggestion) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (pSide > 12.dp) pSide else 12.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_shield),
                            contentDescription = null,
                            tint = palette.subtle,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "Offline calling · no internet needed",
                            fontSize = 9.sp,
                            color = palette.subtle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val previewRows = listOf(
                    listOf(Triple("1", "", "voicemail"), Triple("2", "ABC", ""), Triple("3", "DEF", "")),
                    listOf(Triple("4", "GHI", ""), Triple("5", "JKL", ""), Triple("6", "MNO", ""))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = pSide, end = pSide, top = pTop, bottom = pBottom),
                    verticalArrangement = Arrangement.spacedBy(pRowGap, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    previewRows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(pColGap, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { (digit, letters, badge) ->
                                Column(
                                    modifier = Modifier
                                        .size(pKey)
                                        .padding(1.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        digit,
                                        fontSize = pDigit,
                                        lineHeight = (pDigit.value + 1).sp,
                                        fontWeight = fontWeight,
                                        fontFamily = fontFamily,
                                        color = palette.digit
                                    )
                                    if (badge == "voicemail") {
                                        Icon(
                                            painterResource(R.drawable.voicemail_24dp),
                                            contentDescription = null,
                                            tint = palette.digit,
                                            modifier = Modifier.size((pDigit.value * 0.7f).dp)
                                        )
                                    } else if (badge == "plus") {
                                        Text("+", fontSize = (pDigit.value * 0.5f).sp, color = palette.digit)
                                    } else if (showLetters && letters.isNotEmpty()) {
                                        Text(
                                            letters,
                                            fontSize = pLetter,
                                            lineHeight = (pLetter.value + 1).sp,
                                            letterSpacing = (0.8f * scale).sp,
                                            color = palette.letter,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = buttonOverlap)
                    .size(buttonSize)
                    .clip(CircleShape)
                    .background(palette.callEnabled),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_call),
                    contentDescription = "Call preview",
                    tint = palette.callIcon,
                    modifier = Modifier.size((28f * scale).coerceAtLeast(12f).dp)
                )
            }
        }
    }
}
