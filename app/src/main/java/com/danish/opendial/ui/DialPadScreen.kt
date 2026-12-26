package com.danish.opendial.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.util.DialPadResize
import com.danish.opendial.util.PhoneUtils
import kotlin.math.roundToInt

/**
 * Full-screen Dial Pad. Shows the reference-style Dock panel by default, or the
 * fully customisable Classic layout when chosen in Dial pad settings.
 */
@Composable
fun DialPadScreen(
    vm: DialerViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenContacts: () -> Unit
) {
    if (vm.custom.settings.dialPadLook == "dock") {
        DialPadDockScreen(vm, onBack, onOpenSettings, onOpenContacts)
    } else {
        ClassicDialPadScreen(vm, onBack, onOpenSettings, onOpenContacts)
    }
}

/**
 * Classic full-screen Dial Pad with a soft blue-white surface, rounded key grid and
 * every key/layout dimension driven by the Dial Pad customization settings.
 */
@Composable
private fun ClassicDialPadScreen(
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

    val systemDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val dpSettings = vm.custom.settings
    val palette = dialPadPalette(dpSettings.dialPadBackground, systemDark, accent)
    val dark = palette.dark
    val pageTop = palette.top
    val pageBottom = palette.bottom
    val cardBg = palette.card
    val cardBorder = palette.cardBorder
    val digitColor = palette.digit
    val letterColor = palette.letter
    val subtleText = palette.subtle
    val topBtnBg = palette.topButtonBg
    val baseKeySize = dpSettings.dialPadKeySize.coerceIn(44, 92)
    val baseDigitSize = dpSettings.dialPadDigitSize.coerceIn(16, 40)
    val baseLetterSize = dpSettings.dialPadLetterSize.coerceIn(8, 18)
    // Local resize overrides update every drag frame; settings are saved once on release.
    var resizeKey by remember { mutableStateOf<Float?>(null) }
    var resizeDigit by remember { mutableStateOf<Float?>(null) }
    var resizeLetter by remember { mutableStateOf<Float?>(null) }
    var resizing by remember { mutableStateOf(false) }
    val keySize = (resizeKey ?: baseKeySize.toFloat()).roundToInt().coerceIn(44, 92)
    val digitSize = (resizeDigit ?: baseDigitSize.toFloat()).roundToInt().coerceIn(16, 40)
    val letterSize = (resizeLetter ?: baseLetterSize.toFloat()).roundToInt().coerceIn(8, 18)
    val rowGap = dpSettings.dialPadGap.coerceIn(2, 24)
    val columnGap = dpSettings.dialPadColumnGap.coerceIn(2, 24)
    val sidePad = dpSettings.dialPadSidePadding.coerceIn(0, 40)
    val topPad = dpSettings.dialPadTopPadding.coerceIn(0, 40)
    val bottomPad = dpSettings.dialPadBottomPadding.coerceIn(0, 40)
    val corner = dpSettings.dialPadCorner.coerceIn(8, 50)
    val keyShape = dialPadShapeFor(dpSettings.dialPadShape, keySize.toFloat(), corner)
    val keyVisual = dialPadKeyVisual(dpSettings.dialPadKeyStyle, dark)
    val (digitFontFamily, digitFontWeight) = dialPadDigitFont(dpSettings.dialPadFont)
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    // Keep three columns on screen even with very large custom keys or paddings.
    val effectiveKeySize = keySize.coerceAtMost(
        ((screenWidthDp - sidePad * 2 - columnGap * 2) / 3).coerceAtLeast(40)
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

    // Transparent backdrop: Home (Recents / Contacts) stays visible behind the pad.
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
                    .background(cardBg.copy(alpha = 0.95f))
                    .border(1.dp, cardBorder, RoundedCornerShape(28.dp))
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundIconSurface(
                    icon = R.drawable.ic_arrow_back,
                    desc = "Back",
                    bg = Color.Transparent,
                    tint = subtleText,
                    border = Color.Transparent,
                    shadowDp = 0.dp,
                    onClick = onBack
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Dial Pad",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = digitColor,
                    letterSpacing = (-0.3).sp
                )
                Spacer(Modifier.weight(1f))
                RoundIconSurface(
                    icon = R.drawable.ic_settings,
                    desc = "Dial pad settings",
                    bg = Color.Transparent,
                    tint = subtleText,
                    border = Color.Transparent,
                    shadowDp = 0.dp,
                    onClick = onOpenSettings
                )
            }

            // ---- Draggable middle: number card + suggestion + keys -----------
            // Vertical position (0 % top - 100 % bottom) shifts the whole pad block inside
            // the free space between the header and the bottom action bar. Dragging the pad
            // up/down updates the position directly; when the pad overflows it scrolls.
            var viewportHeightPx by remember { mutableStateOf(0) }
            var contentHeightPx by remember { mutableStateOf(0) }
            val localDensity = LocalDensity.current
            var dragPosition by remember(dpSettings.dialPadVerticalPosition) {
                mutableStateOf(dpSettings.dialPadVerticalPosition.coerceIn(0, 100).toFloat())
            }
            val currentPosition by rememberUpdatedState(dragPosition)
            var dragging by remember { mutableStateOf(false) }
            val freePx = (viewportHeightPx - contentHeightPx).coerceAtLeast(0)
            val canDrag = freePx > 0
            val verticalPosition = dragPosition.coerceIn(0f, 100f)
            val extraTop = if (canDrag) {
                with(localDensity) { freePx.toDp() } * (verticalPosition / 100f)
            } else {
                0.dp
            }
            val dragModifier = if (canDrag) {
                Modifier.pointerInput(canDrag, freePx) {
                    var startPercent = 0f
                    var accumulated = 0f
                    var lastPercent = 0f
                    fun commit() {
                        dragging = false
                        val snapped = lastPercent.roundToInt().coerceIn(0, 100)
                        dragPosition = snapped.toFloat()
                        vm.updateSettings { it.copy(dialPadVerticalPosition = snapped) }
                    }
                    detectVerticalDragGestures(
                        onDragStart = {
                            startPercent = currentPosition
                            accumulated = 0f
                            lastPercent = startPercent
                            dragging = true
                        },
                        onDragCancel = { commit() },
                        onDragEnd = { commit() },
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
            // Drag the handle at the top of the pad block up to grow the keys, down to shrink them.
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
            val padScrollState = rememberScrollState()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { viewportHeightPx = it.height }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(padScrollState, enabled = !canDrag)
                        .then(dragModifier)
                ) {
                    Spacer(Modifier.height(4.dp + extraTop))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { contentHeightPx = it.height }
                    ) {
                        // Top handle: drag up / down to resize the dial pad.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .then(resizeModifier),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(subtleText.copy(alpha = 0.40f))
                            )
                        }
                        if (dpSettings.dialPadShowNumberCard) {
                            // Number card
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = cardBg,
                                border = BorderStroke(1.dp, cardBorder),
                                shadowElevation = if (dark) 0.dp else 3.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (draft.isEmpty()) {
                                            Text(
                                                "Enter a number",
                                                fontSize = 19.sp,
                                                color = subtleText.copy(alpha = 0.65f)
                                            )
                                        } else {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = draft,
                                                    fontSize = 28.sp,
                                                    lineHeight = 34.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = digitFontFamily,
                                                    letterSpacing = 0.4.sp,
                                                    color = digitColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(Modifier.width(2.dp))
                                                BlinkingCursor(color = digitColor)
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .clickable(enabled = draft.isNotBlank()) { copyNumber() },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painterResource(R.drawable.ic_content_copy_fill),
                                                contentDescription = "Copy number",
                                                tint = if (draft.isNotBlank()) accent else subtleText.copy(alpha = 0.4f),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = draft.ifEmpty { "Number preview" },
                                            fontSize = 12.sp,
                                            color = subtleText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { if (vm.dialDraft.isNotEmpty()) vm.dialDraft = vm.dialDraft.dropLast(1) },
                                            enabled = draft.isNotEmpty(),
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                painterResource(R.drawable.ic_round_backspace_24),
                                                contentDescription = "Delete digit",
                                                tint = if (draft.isNotEmpty()) subtleText else subtleText.copy(alpha = 0.32f),
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }

                        } else if (draft.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = draft,
                                    fontSize = 30.sp,
                                    lineHeight = 36.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = digitFontFamily,
                                    letterSpacing = 0.6.sp,
                                    color = digitColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(3.dp))
                                BlinkingCursor(color = digitColor)
                            }
                        }

                        if (dpSettings.dialPadShowSuggestion) {
                            // Suggestion / contact row
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 26.dp, vertical = 2.dp)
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
                                                    .clickable {
                                                        PhoneUtils.call(context, matched.number)
                                                        vm.dialDraft = ""
                                                        onBack()
                                                    }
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
                                                    .clickable {
                                                        PhoneUtils.call(context, matched.number)
                                                        vm.dialDraft = ""
                                                        onBack()
                                                    },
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
                                                .clickable { PhoneUtils.addToContacts(context, draft) }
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

                        // Soft dial keys — every side is driven by Dial Pad settings.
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
                                .padding(start = sidePad.dp, end = sidePad.dp, top = topPad.dp, bottom = bottomPad.dp),
                            verticalArrangement = Arrangement.spacedBy(rowGap.dp, Alignment.CenterVertically),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            keys.chunked(3).forEach { rowKeys ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(columnGap.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    rowKeys.forEach { (digit, letters, badge) ->
                                        Box(
                                            modifier = Modifier.shadow(
                                                elevation = keyVisual.shadowElevation,
                                                shape = keyShape,
                                                clip = false
                                            )
                                        ) {
                                            DialpadKey(
                                                digit = digit,
                                                letters = letters,
                                                badge = badge,
                                                digitColor = digitColor,
                                                letterColor = letterColor,
                                                accentColor = accent,
                                                keyColor = keyVisual.keyColor,
                                                size = effectiveKeySize.dp,
                                                digitSize = digitSize,
                                                shape = keyShape,
                                                showLetters = dpSettings.dialPadShowLetters,
                                                haptic = dpSettings.dialPadHaptic,
                                                letterSize = letterSize,
                                                borderColor = keyVisual.borderColor,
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
                    }
                }
                if (dragging || resizing) {
                    SurfaceBadge(
                        text = if (resizing) "Size $keySize dp" else "Position ${dragPosition.roundToInt()}%",
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }

            // ---- Bottom actions: customize · call pill · contacts / add -----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Quick customization panel (bottom sheet with all size / style controls).
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .shadow(if (dark) 0.dp else 2.dp, CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(cardBg)
                        .border(1.dp, cardBorder, CircleShape)
                        .clickable { showCustomize = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_style),
                        contentDescription = "Customize dial pad",
                        tint = accent,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(116.dp)
                        .height(52.dp)
                        .shadow(if (callEnabled) 10.dp else 0.dp, RoundedCornerShape(50), clip = false)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (callEnabled) accent else palette.callDisabled
                        )
                        .clickable(enabled = callEnabled) {
                            val number = draft.trim()
                            if (number.isNotEmpty()) {
                                PhoneUtils.call(context, number)
                                vm.dialDraft = ""
                                onBack()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_call),
                        contentDescription = "Call",
                        tint = if (callEnabled) onAccent else if (dark) letterColor else Color(0xFF93A9CC),
                        modifier = Modifier.size(23.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .shadow(if (dark) 0.dp else 2.dp, RoundedCornerShape(16.dp), clip = false)
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                        .clickable {
                            if (callEnabled) PhoneUtils.addToContacts(context, draft) else onOpenContacts()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(if (callEnabled) R.drawable.ic_person_add else R.drawable.ic_contacts),
                        contentDescription = if (callEnabled) "Add to contacts" else "Contacts",
                        tint = if (callEnabled) accent else subtleText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (operatorName.isNotBlank()) {
                Text(
                    operatorName,
                    fontSize = 12.sp,
                    color = subtleText,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 6.dp)
                )
            } else {
                Spacer(Modifier.height(8.dp))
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
internal fun BlinkingCursor(color: Color, height: Dp = 28.dp) {
    val transition = rememberInfiniteTransition(label = "cursor")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(animation = tween(520), repeatMode = RepeatMode.Reverse),
        label = "cursorAlpha"
    )
    Box(
        modifier = Modifier
            .width(2.dp)
            .height(height)
            .background(color.copy(alpha = alpha))
    )
}

@Composable
internal fun RoundIconSurface(
    icon: Int,
    desc: String,
    bg: Color,
    tint: Color,
    border: Color,
    shadowDp: Dp,
    size: Dp = 38.dp,
    iconSize: Dp = 19.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .shadow(shadowDp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(icon),
            contentDescription = desc,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}
