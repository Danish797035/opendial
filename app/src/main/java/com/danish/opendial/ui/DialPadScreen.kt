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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.util.DialPadLayout
import com.danish.opendial.util.DialPadResize
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.T9Matcher
import kotlin.math.roundToInt

/**
 * Popup Dial Pad shown over Home. Shows the reference-style Dock panel by default, or
 * the fully customisable Classic layout when chosen in Dial pad settings. Tap outside
 * the popup to close it; the pad itself never moves when dragged.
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
 * Classic popup Dial Pad: a compact rounded card over Home with a soft surface, number
 * card, suggestion row, fully customisable key grid and Material bottom actions.
 * Tapping outside closes it; dragging never moves it, the top handle resizes keys.
 */
@OptIn(ExperimentalFoundationApi::class)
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
    val t9Matches = remember(draft, vm.contacts) {
        T9Matcher.search(draft, vm.contacts, limit = 5)
    }
    val matched = t9Matches.firstOrNull()?.contact
    val matchedTag = t9Matches.firstOrNull()?.matchReason?.let {
        when (it) {
            T9Matcher.Reason.NAME_PREFIX,
            T9Matcher.Reason.NAME_INITIALS,
            T9Matcher.Reason.NAME_WORD_PREFIX -> "T9"
            else -> null
        }
    }
    val extraMatches = remember(t9Matches) {
        if (t9Matches.size > 1) t9Matches.drop(1).map { it.contact } else emptyList()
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
    val cardBg = palette.card
    val cardBorder = palette.cardBorder
    val digitColor = palette.digit
    val letterColor = palette.letter
    val subtleText = palette.subtle
    val baseKeySize = dpSettings.dialPadKeySize.coerceIn(DialPadResize.MIN_KEY, DialPadResize.MAX_KEY)
    val baseDigitSize = dpSettings.dialPadDigitSize.coerceIn(DialPadResize.MIN_DIGIT, DialPadResize.MAX_DIGIT)
    val baseLetterSize = dpSettings.dialPadLetterSize.coerceIn(DialPadResize.MIN_LETTER, DialPadResize.MAX_LETTER)
    // Local resize overrides update every drag frame; settings are saved once on release.
    var resizeKey by remember { mutableStateOf<Float?>(null) }
    var resizeDigit by remember { mutableStateOf<Float?>(null) }
    var resizeLetter by remember { mutableStateOf<Float?>(null) }
    var resizing by remember { mutableStateOf(false) }
    val keySize = (resizeKey ?: baseKeySize.toFloat()).roundToInt()
        .coerceIn(DialPadResize.MIN_KEY, DialPadResize.MAX_KEY)
    val digitSize = (resizeDigit ?: baseDigitSize.toFloat()).roundToInt()
        .coerceIn(DialPadResize.MIN_DIGIT, DialPadResize.MAX_DIGIT)
    val letterSize = (resizeLetter ?: baseLetterSize.toFloat()).roundToInt()
        .coerceIn(DialPadResize.MIN_LETTER, DialPadResize.MAX_LETTER)
    val rowGap = dpSettings.dialPadGap.coerceIn(0, 24)
    val columnGap = dpSettings.dialPadColumnGap.coerceIn(0, 24)
    val sidePad = dpSettings.dialPadSidePadding.coerceIn(0, 40)
    val topPad = dpSettings.dialPadTopPadding.coerceIn(0, 40)
    val bottomPad = dpSettings.dialPadBottomPadding.coerceIn(0, 40)
    val corner = dpSettings.dialPadCorner.coerceIn(8, 50)
    val keyShape = dialPadShapeFor(dpSettings.dialPadShape, keySize.toFloat(), corner)
    val keyVisual = dialPadKeyVisual(dpSettings.dialPadKeyStyle, dark, palette)
    val (digitFontFamily, digitFontWeight) = dialPadDigitFont(dpSettings.dialPadFont)
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    // Compact phone popup: grid-driven width with a slightly wider minimum for the action bar.
    val metrics = remember(keySize, screenWidthDp, sidePad, columnGap) {
        DialPadLayout.metrics(keySize, screenWidthDp, sidePad, columnGap, minCardWidthDp = 292f)
    }
    val effectiveKeySize = metrics.keySize
    val popupWidth = metrics.widthDp.dp
    val draftNumberSize = (digitSize + 4).coerceIn(20, 30).sp
    val numberSize = when {
        draft.length > 16 -> 18.sp
        draft.length > 12 -> 22.sp
        else -> draftNumberSize
    }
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

    // Popup: Classic also floats as a compact rounded card over Home. Tapping outside the
    // card closes it, dragging never moves it, and the top handle resizes its keys.
    val blockTaps = remember { MutableInteractionSource() }
    val verticalPosition = dpSettings.dialPadVerticalPosition.coerceIn(0, 100)
    val padScrollState = rememberScrollState()

    // Drag the handle at the top of the popup up to grow the keys, down to shrink them.
    val currentKeySize by rememberUpdatedState(baseKeySize)
    val currentDigitSize by rememberUpdatedState(baseDigitSize)
    val currentLetterSize by rememberUpdatedState(baseLetterSize)
    fun commitResize() {
        resizing = false
        val k = (resizeKey ?: currentKeySize.toFloat()).roundToInt()
            .coerceIn(DialPadResize.MIN_KEY, DialPadResize.MAX_KEY)
        val d = (resizeDigit ?: currentDigitSize.toFloat()).roundToInt()
            .coerceIn(DialPadResize.MIN_DIGIT, DialPadResize.MAX_DIGIT)
        val l = (resizeLetter ?: currentLetterSize.toFloat()).roundToInt()
            .coerceIn(DialPadResize.MIN_LETTER, DialPadResize.MAX_LETTER)
        vm.updateSettings { it.copy(dialPadKeySize = k, dialPadDigitSize = d, dialPadLetterSize = l) }
        resizeKey = null
        resizeDigit = null
        resizeLetter = null
    }
    val resizeModifier = Modifier.pointerInput(Unit) {
        var startKey = 56
        var startDigit = 22
        var startLetter = 9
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
    val placeholderStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 17.sp,
        fontWeight = FontWeight.Medium
    )

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            val maxPopupHeight = maxHeight
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (verticalPosition > 0) {
                    Spacer(Modifier.weight(verticalPosition.toFloat()))
                }
                val popupShape = remember { RoundedCornerShape(28.dp) }
                Column(
                    modifier = Modifier
                        .width(popupWidth)
                        .heightIn(max = maxPopupHeight)
                        .shadow(if (dark) 0.dp else 8.dp, popupShape, clip = false)
                        .clip(popupShape)
                        .background(cardBg)
                        .border(1.dp, cardBorder, popupShape)
                        .clickable(
                            interactionSource = blockTaps,
                            indication = null,
                            onClick = {}
                        )
                        .padding(top = 2.dp, bottom = 4.dp)
                ) {
                    // Compact top row: centred resize handle + settings shortcut.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        DialPadResizeHandle(
                            resizing = resizing,
                            keySize = keySize,
                            handleColor = subtleText,
                            textColor = digitColor,
                            modifier = Modifier.then(resizeModifier)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 4.dp)
                        ) {
                            RoundIconSurface(
                                icon = R.drawable.ic_settings,
                                desc = "Dial pad settings",
                                bg = subtleText.copy(alpha = 0.08f),
                                tint = subtleText,
                                border = Color.Transparent,
                                shadowDp = 0.dp,
                                size = 32.dp,
                                iconSize = 16.dp,
                                onClick = onOpenSettings
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(padScrollState)
                    ) {
                        if (dpSettings.dialPadShowNumberCard) {
                            // Compact Material number card: copy · number · backspace.
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = cardBg,
                                border = BorderStroke(1.dp, cardBorder),
                                shadowElevation = if (dark) 0.dp else 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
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
                                            tint = if (draft.isNotBlank()) accent.copy(alpha = 0.85f)
                                            else subtleText.copy(alpha = 0.35f),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (draft.isEmpty()) {
                                            Text(
                                                "Enter a number",
                                                style = placeholderStyle,
                                                color = subtleText.copy(alpha = 0.72f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = draft,
                                                    fontSize = numberSize,
                                                    lineHeight = (numberSize.value + 4).sp,
                                                    fontWeight = digitFontWeight,
                                                    fontFamily = digitFontFamily,
                                                    letterSpacing = 0.4.sp,
                                                    color = digitColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Spacer(Modifier.width(2.dp))
                                                BlinkingCursor(color = digitColor, height = 22.dp)
                                            }
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .combinedClickable(
                                                enabled = draft.isNotEmpty(),
                                                onClick = { if (vm.dialDraft.isNotEmpty()) vm.dialDraft = vm.dialDraft.dropLast(1) },
                                                onLongClick = { vm.dialDraft = "" }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painterResource(R.drawable.ic_round_backspace_24),
                                            contentDescription = "Delete digit (hold to clear)",
                                            tint = if (draft.isNotEmpty()) subtleText
                                            else subtleText.copy(alpha = 0.32f),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        } else if (draft.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 8.dp, top = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = draft,
                                        fontSize = numberSize,
                                        lineHeight = (numberSize.value + 4).sp,
                                        fontWeight = digitFontWeight,
                                        fontFamily = digitFontFamily,
                                        letterSpacing = 0.4.sp,
                                        color = digitColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    BlinkingCursor(color = digitColor, height = 22.dp)
                                }
                                IconButton(
                                    onClick = { if (vm.dialDraft.isNotEmpty()) vm.dialDraft = vm.dialDraft.dropLast(1) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_round_backspace_24),
                                        contentDescription = "Delete digit",
                                        tint = subtleText,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        if (dpSettings.dialPadShowSuggestion) {
                            val waPhone = remember(draft, vm.whatsAppIndex) { vm.whatsAppPhone(draft) }
                            DialPadSuggestionRow(
                                matched = matched,
                                draft = draft,
                                digitColor = digitColor,
                                subtleText = subtleText,
                                accent = accent,
                                onCallMatched = {
                                    val number = matched?.number ?: return@DialPadSuggestionRow
                                    PhoneUtils.call(context, number)
                                    vm.dialDraft = ""
                                    onBack()
                                },
                                onAddContact = { PhoneUtils.addToContacts(context, draft) },
                                onOpenSms = { PhoneUtils.sendSms(context, draft) },
                                onOpenWhatsApp = { PhoneUtils.openWhatsApp(context, draft, waPhone) },
                                showWhatsApp = waPhone != null,
                                matchTag = matchedTag,
                                extraMatches = extraMatches,
                                onCallContact = { contact ->
                                    PhoneUtils.call(context, contact.number)
                                    vm.dialDraft = ""
                                    onBack()
                                },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 1.dp)
                            )
                        }

                        Spacer(Modifier.height(2.dp))
                        // Soft dial keys — every side is driven by Dial pad settings.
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

                    // Material bottom actions: customize · call pill · contacts / add.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .shadow(if (dark) 0.dp else 2.dp, CircleShape, clip = false)
                                .clip(CircleShape)
                                .background(lerp(cardBg, digitColor, 0.06f))
                                .border(1.dp, cardBorder, CircleShape)
                                .clickable { showCustomize = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_style),
                                contentDescription = "Customize dial pad",
                                tint = accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        DialPadCallButton(
                            size = 46.dp,
                            width = 108.dp,
                            shape = RoundedCornerShape(50),
                            enabled = callEnabled,
                            background = accent,
                            disabledBackground = palette.callDisabled,
                            iconTint = onAccent,
                            disabledIconTint = if (dark) letterColor else Color(0xFF93A9CC),
                            elevation = 8.dp,
                            iconSize = 22.dp,
                            onClick = {
                                val number = draft.trim()
                                if (number.isNotEmpty()) {
                                    PhoneUtils.call(context, number)
                                    vm.dialDraft = ""
                                    onBack()
                                }
                            }
                        )
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .shadow(if (dark) 0.dp else 2.dp, RoundedCornerShape(14.dp), clip = false)
                                .clip(RoundedCornerShape(14.dp))
                                .background(lerp(cardBg, digitColor, 0.06f))
                                .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    if (callEnabled) PhoneUtils.addToContacts(context, draft) else onOpenContacts()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(if (callEnabled) R.drawable.ic_person_add else R.drawable.ic_contacts),
                                contentDescription = if (callEnabled) "Add to contacts" else "Contacts",
                                tint = if (callEnabled) accent else subtleText,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    if (operatorName.isNotBlank()) {
                        Text(
                            operatorName,
                            fontSize = 11.sp,
                            color = subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(start = 12.dp, end = 12.dp, bottom = 2.dp)
                        )
                    } else {
                        Spacer(Modifier.height(4.dp))
                    }
                }
                if (verticalPosition < 100) {
                    Spacer(Modifier.weight((100 - verticalPosition).toFloat()))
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
