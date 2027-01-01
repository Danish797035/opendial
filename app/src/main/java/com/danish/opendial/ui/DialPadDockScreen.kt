package com.danish.opendial.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.data.AppCustomSettings
import com.danish.opendial.data.ContactItem
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.util.DialPadLayout
import com.danish.opendial.util.DialPadResize
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.T9Matcher
import kotlin.math.roundToInt

private val CLIPBOARD_PHONE_REGEX = Regex("^(?:\\+?[0-9]|\\([0-9])[0-9\\s\\-().]{4,20}$")

private fun readClipboardPhoneNumber(context: android.content.Context): String = try {
    val cm = context.getSystemService(ClipboardManager::class.java)
    val clip = cm?.primaryClip
    if (clip != null && clip.itemCount > 0) {
        val raw = clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
        if (CLIPBOARD_PHONE_REGEX.matches(raw)) {
            val cleaned = raw.filter { it.isDigit() || it == '+' }
            if (cleaned.count { it.isDigit() } in 5..15) cleaned else ""
        } else {
            ""
        }
    } else {
        ""
    }
} catch (_: Exception) {
    ""
}

/**
 * Dock look: a single rounded popup panel with the typed number, a red backspace,
 * borderless digits and a green circular call button sitting in a curved notch at the
 * bottom. Tapping outside closes it; the top handle resizes the keys and the pad never
 * moves when dragged.
 */
@OptIn(ExperimentalFoundationApi::class)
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
    val isDark = palette.dark
    val (digitFontFamily, digitFontWeight) = dialPadDigitFont(settings.dialPadFont)
    val baseKeySize = settings.dialPadKeySize.coerceIn(DialPadResize.MIN_KEY, DialPadResize.MAX_KEY)
    val baseDigitSize = settings.dialPadDigitSize.coerceIn(DialPadResize.MIN_DIGIT, DialPadResize.MAX_DIGIT)
    val baseLetterSize = settings.dialPadLetterSize.coerceIn(DialPadResize.MIN_LETTER, DialPadResize.MAX_LETTER)
    // Local resize overrides update on every drag frame; settings are saved once on release.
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
    val rowGap = settings.dialPadGap.coerceIn(0, 24)
    val columnGap = settings.dialPadColumnGap.coerceIn(0, 24)
    val sidePad = settings.dialPadSidePadding.coerceIn(0, 40)
    val topPad = settings.dialPadTopPadding.coerceIn(0, 40)
    val bottomPad = settings.dialPadBottomPadding.coerceIn(0, 40)
    val corner = settings.dialPadCorner.coerceIn(8, 50)
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    // Phone-sized popup: compact width from the key grid, capped so it never looks desktop-wide.
    val metrics = remember(keySize, screenWidthDp, sidePad, columnGap) {
        DialPadLayout.metrics(keySize, screenWidthDp, sidePad, columnGap)
    }
    val effectiveKeySize = metrics.keySize
    val popupWidth = metrics.widthDp.dp
    val keyShape = dialPadShapeFor(settings.dialPadShape, effectiveKeySize.toFloat(), corner)
    val keyVisual = dockKeyVisual(settings.dialPadKeyStyle, palette)
    val draftNumberSize = (digitSize + 8).coerceIn(24, 34).sp
    val numberSize = when {
        draft.length > 16 -> 19.sp
        draft.length > 12 -> 23.sp
        draft.length > 9 -> 27.sp
        else -> draftNumberSize
    }
    val callEnabled = draft.isNotBlank()
    val waPhone = remember(draft, vm.whatsAppIndex) { vm.whatsAppPhone(draft) }
    val showWa = waPhone != null
    val view = LocalView.current
    var clipboardNumber by remember { mutableStateOf("") }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, draft.isEmpty()) {
        if (draft.isNotEmpty()) {
            clipboardNumber = ""
            onDispose {}
        } else {
            clipboardNumber = readClipboardPhoneNumber(context)
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    clipboardNumber = readClipboardPhoneNumber(context)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
    }
    val enterAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enterAnim.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow))
    }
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

    // Drag the top handle of the Dock panel up to grow the dial pad, down to shrink it.
    // Key, digit and letter sizes scale together and are saved once on release.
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
        var startKey = DialPadResize.MIN_KEY.coerceAtLeast(56)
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

    // Popup: the dial pad floats as a compact rounded card over Home. Tapping outside the
    // card closes it, dragging never moves it, and the top handle resizes its keys.
    val blockTaps = remember { MutableInteractionSource() }
    val verticalPosition = settings.dialPadVerticalPosition.coerceIn(0, 100)
    val scrollState = rememberScrollState()
    val placeholderStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 17.sp,
        fontWeight = FontWeight.Medium
    )

    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val sheetBg = when {
        settings.dialPadBackground == "auto" && isDark && vm.uiPrefs.blackTheme -> Color(0xFF0A0A0C)
        settings.dialPadBackground == "auto" && isDark -> Color(0xFF141820)
        settings.dialPadBackground == "auto" -> Color(0xFFFFFFFF)
        else -> palette.panel
    }
    val sheetTopRim = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f)
    val bigNumberSp = when {
        draft.length > 16 -> 22.sp
        draft.length > 12 -> 28.sp
        draft.length > 9 -> 34.sp
        else -> 40.sp
    }
    val wideKeyHeight = effectiveKeySize.coerceIn(DialPadResize.MIN_KEY, 84).dp
    val sheetDigitSp = digitSize.coerceIn(DialPadResize.MIN_DIGIT, DialPadResize.MAX_DIGIT)
    val sheetLetterSp = letterSize.coerceIn(DialPadResize.MIN_LETTER, DialPadResize.MAX_LETTER)

    Box(modifier = Modifier.fillMaxSize()) {
        // Edge-to-edge flagship bottom-sheet dial pad — completely covers bottom nav bar (zero overlap).
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding()
                .fillMaxWidth()
                .heightIn(max = (LocalConfiguration.current.screenHeightDp - 48).dp)
                .graphicsLayer {
                    val p = enterAnim.value
                    alpha = p.coerceIn(0f, 1f)
                    translationY = (1f - p) * 140f
                }
                .shadow(24.dp, sheetShape, clip = false)
                .clip(sheetShape)
                .background(sheetBg)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(listOf(sheetTopRim, Color.Transparent)),
                    shape = sheetShape
                )
                .clickable(
                    interactionSource = blockTaps,
                    indication = null,
                    onClick = {}
                )
                .navigationBarsPadding()
                .padding(top = 2.dp, bottom = 12.dp)
        ) {
            // Slim top row solely for the drag/resize handle so it never overlaps icons or text.
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                DialPadResizeHandle(
                    resizing = resizing,
                    keySize = keySize,
                    handleColor = palette.subtle,
                    textColor = palette.digit,
                    modifier = Modifier.then(resizeModifier)
                )
            }
            // Shortcuts row below the handle: Save / Operator · Customize · Settings.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (callEnabled) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent.copy(alpha = 0.14f))
                            .clickable { PhoneUtils.addToContacts(context, draft) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_person_add),
                            contentDescription = "Add to contacts",
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "Save",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                    }
                } else if (operatorName.isNotBlank()) {
                    Text(
                        operatorName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.subtle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                } else {
                    Spacer(Modifier.width(36.dp))
                }
                Spacer(Modifier.width(8.dp))
                Spacer(Modifier.weight(1f))
                RoundIconSurface(
                    icon = R.drawable.ic_style,
                    desc = "Customize dial pad",
                    bg = palette.digit.copy(alpha = if (isDark) 0.08f else 0.06f),
                    tint = palette.subtle,
                    border = Color.Transparent,
                    shadowDp = 0.dp,
                    size = 34.dp,
                    iconSize = 17.dp,
                    onClick = { showCustomize = true }
                )
                Spacer(Modifier.width(6.dp))
                RoundIconSurface(
                    icon = R.drawable.ic_settings,
                    desc = "Dial pad settings",
                    bg = palette.digit.copy(alpha = if (isDark) 0.08f else 0.06f),
                    tint = palette.subtle,
                    border = Color.Transparent,
                    shadowDp = 0.dp,
                    size = 34.dp,
                    iconSize = 17.dp,
                    onClick = onOpenSettings
                )
            }

            // Scrollable middle (display + suggestions + full-width keys) so even tiny screens never clip.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState)
            ) {
                if (settings.dialPadShowNumberCard || draft.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 66.dp)
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (draft.isEmpty()) {
                            if (clipboardNumber.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(accent.copy(alpha = 0.14f))
                                        .clickable {
                                            vm.dialDraft = clipboardNumber
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_content_copy_fill),
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Paste $clipboardNumber",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Text(
                                    "Enter number",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.subtle.copy(alpha = 0.45f)
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = draft,
                                    fontSize = bigNumberSp,
                                    lineHeight = (bigNumberSp.value + 6).sp,
                                    letterSpacing = 1.0.sp,
                                    fontWeight = digitFontWeight,
                                    fontFamily = digitFontFamily,
                                    color = palette.digit,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(Modifier.width(3.dp))
                                BlinkingCursor(color = accent, height = (bigNumberSp.value * 0.78f).coerceIn(20f, 32f).dp)
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(palette.digit.copy(alpha = if (isDark) 0.10f else 0.07f))
                                        .clickable { copyNumber() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_content_copy_fill),
                                        contentDescription = "Copy number",
                                        tint = palette.subtle,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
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
                        onOpenSms = { PhoneUtils.sendSms(context, draft) },
                        onOpenWhatsApp = { PhoneUtils.openWhatsApp(context, draft, waPhone) },
                        showWhatsApp = showWa,
                        matchTag = matchedTag,
                        extraMatches = extraMatches,
                        onCallContact = { contact ->
                            PhoneUtils.call(context, contact.number)
                            vm.dialDraft = ""
                            onBack()
                        },
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
                    )
                }

                Spacer(Modifier.height(8.dp))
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
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val wideKeyWidth = ((maxWidth.value - 2f * sidePad - 2f * columnGap) / 3f)
                        .coerceAtMost(126f)
                        .coerceAtLeast(DialPadResize.MIN_KEY.toFloat())
                        .dp
                    val actualKeyWidth = if (settings.dialPadShape == "circle") {
                        minOf(wideKeyHeight, wideKeyWidth)
                    } else {
                        wideKeyWidth
                    }
                    val actualKeyHeight = if (settings.dialPadShape == "circle") actualKeyWidth else wideKeyHeight
                    val sheetKeyShape = dialPadShapeFor(
                        settings.dialPadShape,
                        minOf(actualKeyWidth.value, actualKeyHeight.value),
                        corner
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = sidePad.dp, end = sidePad.dp, top = topPad.dp, bottom = bottomPad.dp),
                        verticalArrangement = Arrangement.spacedBy(rowGap.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        keys.chunked(3).forEach { rowKeys ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(columnGap.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                rowKeys.forEach { (digit, letters, badge) ->
                                    Box(
                                        modifier = Modifier.shadow(
                                            elevation = keyVisual.shadowElevation,
                                            shape = sheetKeyShape,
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
                                            keyColor = keyVisual.keyColor,
                                            size = actualKeyHeight,
                                            width = actualKeyWidth,
                                            digitSize = sheetDigitSp,
                                            shape = sheetKeyShape,
                                            showLetters = settings.dialPadShowLetters,
                                            haptic = settings.dialPadHaptic,
                                            letterSize = sheetLetterSp,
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

            // Grounded flagship bottom action row — ONE Backspace at thumb + wide glowing Call pill + WhatsApp/Contacts.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    RoundIconSurface(
                        icon = if (showWa) R.drawable.ic_whatsapp else R.drawable.ic_contacts,
                        desc = if (showWa) "WhatsApp" else "Contacts",
                        bg = if (showWa) Color(0xFF25D366).copy(alpha = 0.16f)
                        else palette.digit.copy(alpha = if (isDark) 0.08f else 0.06f),
                        tint = if (showWa) Color(0xFF25D366) else palette.subtle,
                        border = Color.Transparent,
                        shadowDp = 0.dp,
                        size = 50.dp,
                        iconSize = 23.dp,
                        onClick = {
                            if (showWa) PhoneUtils.openWhatsApp(context, draft, waPhone)
                            else onOpenContacts()
                        }
                    )
                }
                DialPadCallButton(
                    size = 60.dp,
                    width = 148.dp,
                    shape = RoundedCornerShape(30.dp),
                    enabled = callEnabled,
                    background = palette.callEnabled,
                    disabledBackground = if (isDark) Color.White.copy(alpha = 0.12f) else palette.callDisabled,
                    iconTint = Color.White,
                    disabledIconTint = palette.subtle.copy(alpha = 0.55f),
                    elevation = if (callEnabled) 10.dp else 0.dp,
                    iconSize = 28.dp,
                    onClick = { callDraft() }
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                if (draft.isNotEmpty()) palette.backspace.copy(alpha = 0.14f)
                                else palette.digit.copy(alpha = if (isDark) 0.08f else 0.06f)
                            )
                            .combinedClickable(
                                onClick = {
                                    if (draft.isNotEmpty()) {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        vm.dialDraft = vm.dialDraft.dropLast(1)
                                    } else {
                                        dialVoicemail()
                                    }
                                },
                                onLongClick = {
                                    if (draft.isNotEmpty()) {
                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        vm.dialDraft = ""
                                    }
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(
                                if (draft.isNotEmpty()) R.drawable.ic_round_backspace_24
                                else R.drawable.voicemail_24dp
                            ),
                            contentDescription = if (draft.isNotEmpty()) "Delete (hold to clear)" else "Voicemail",
                            tint = if (draft.isNotEmpty()) palette.backspace else palette.subtle,
                            modifier = Modifier.size(23.dp)
                        )
                    }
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
    modifier: Modifier = Modifier,
    onOpenSms: (() -> Unit)? = null,
    onOpenWhatsApp: (() -> Unit)? = null,
    showWhatsApp: Boolean = false,
    matchTag: String? = null,
    extraMatches: List<ContactItem> = emptyList(),
    onCallContact: ((ContactItem) -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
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
                        if (matchTag != null) {
                            Spacer(Modifier.width(5.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(accent.copy(alpha = 0.14f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    matchTag,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                        }
                        Spacer(Modifier.width(6.dp))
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
                if (extraMatches.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 2.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        extraMatches.forEach { contact ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(subtleText.copy(alpha = 0.10f))
                                    .clickable { onCallContact?.invoke(contact) ?: onCallMatched() }
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    contact.name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = digitColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            draft.isNotBlank() && draft.count { it.isDigit() } >= 3 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QuickPadChip(
                        icon = R.drawable.ic_person_add,
                        label = "Save",
                        tint = accent,
                        bg = accent.copy(alpha = 0.13f),
                        textColor = digitColor,
                        onClick = onAddContact
                    )
                    if (onOpenSms != null) {
                        QuickPadChip(
                            icon = R.drawable.ic_chat,
                            label = "SMS",
                            tint = digitColor.copy(alpha = 0.85f),
                            bg = subtleText.copy(alpha = 0.13f),
                            textColor = digitColor,
                            onClick = onOpenSms
                        )
                    }
                    if (onOpenWhatsApp != null && showWhatsApp) {
                        QuickPadChip(
                            icon = R.drawable.ic_whatsapp,
                            label = "WhatsApp",
                            tint = Color(0xFF25D366),
                            bg = Color(0xFF25D366).copy(alpha = 0.14f),
                            textColor = digitColor,
                            onClick = onOpenWhatsApp
                        )
                    }
                }
            }
            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painterResource(R.drawable.ic_shield),
                        contentDescription = null,
                        tint = subtleText.copy(alpha = 0.72f),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Hold 2–9 for speed dial · 100% offline",
                        fontSize = 11.5.sp,
                        color = subtleText.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickPadChip(
    icon: Int,
    label: String,
    tint: Color,
    bg: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(icon),
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1
        )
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
    val isDark = palette.dark
    val (fontFamily, fontWeight) = dialPadDigitFont(settings.dialPadFont)
    val keySize = settings.dialPadKeySize.coerceIn(DialPadResize.MIN_KEY, DialPadResize.MAX_KEY)
    val digitSize = settings.dialPadDigitSize.coerceIn(DialPadResize.MIN_DIGIT, DialPadResize.MAX_DIGIT)
    val letterSize = settings.dialPadLetterSize.coerceIn(DialPadResize.MIN_LETTER, DialPadResize.MAX_LETTER)
    val rowGap = settings.dialPadGap.coerceIn(0, 24)
    val columnGap = settings.dialPadColumnGap.coerceIn(0, 24)
    val sidePad = settings.dialPadSidePadding.coerceIn(0, 40)
    val topPad = settings.dialPadTopPadding.coerceIn(0, 40)
    val bottomPad = settings.dialPadBottomPadding.coerceIn(0, 40)
    val corner = settings.dialPadCorner.coerceIn(8, 50)
    val showNumber = settings.dialPadShowNumberCard
    val showSuggestion = settings.dialPadShowSuggestion
    val showOp = showOperator && operatorName.isNotBlank()
    val showLetters = settings.dialPadShowLetters
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val metrics = DialPadLayout.metrics(keySize, screenWidthDp, sidePad, columnGap)
    val effKey = metrics.keySize.coerceIn(DialPadResize.MIN_KEY, 84).toFloat()
    val visual = dockKeyVisual(settings.dialPadKeyStyle, palette)
    val sheetBg = when {
        settings.dialPadBackground == "auto" && isDark -> Color(0xFF141820)
        settings.dialPadBackground == "auto" -> Color(0xFFFFFFFF)
        else -> palette.panel
    }
    val sheetTopRim = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(palette.pageTop, palette.pageBottom)))
    ) {
        val sheetW = (maxWidth.value - 20f).coerceAtLeast(140f)
        val previewGridRefW = 3f * 100f + 2f * columnGap + 2f * sidePad
        val widthScale = (sheetW / previewGridRefW.coerceAtLeast(1f)).coerceIn(0.32f, 0.72f)
        val fixed = 22f + (if (showOp) 13f else 0f) + (if (showNumber) 30f else 0f) +
            (if (showSuggestion) 18f else 0f) + 46f
        val variable = 2f * effKey + rowGap + topPad + bottomPad
        val heightScale = if (constraints.hasBoundedHeight) {
            ((maxHeight.value - 12f) / (fixed + variable).coerceAtLeast(1f)).coerceIn(0.24f, 0.72f)
        } else {
            0.72f
        }
        val scale = minOf(widthScale, heightScale).coerceAtLeast(0.24f)

        val rawKeyW = ((sheetW - 2f * sidePad * scale - 2f * columnGap * scale) / 3f).coerceAtLeast(20f)
        val pKeyW = if (settings.dialPadShape == "circle") {
            minOf(effKey * scale, rawKeyW).dp
        } else {
            rawKeyW.coerceAtMost(88f).dp
        }
        val pKeyH = if (settings.dialPadShape == "circle") pKeyW else (effKey * scale).dp
        val pDigit = (digitSize.coerceIn(DialPadResize.MIN_DIGIT, DialPadResize.MAX_DIGIT) * scale).roundToInt().coerceAtLeast(7)
        val pLetter = (letterSize.coerceIn(DialPadResize.MIN_LETTER, DialPadResize.MAX_LETTER) * scale).roundToInt().coerceAtLeast(5)
        val pRowGap = (rowGap * scale).dp
        val pColGap = (columnGap * scale).dp
        val pSide = (sidePad * scale).dp
        val pTop = (topPad * scale).dp
        val pBottom = (bottomPad * scale).dp
        val sheetShape = RoundedCornerShape(topStart = (28f * scale).dp, topEnd = (28f * scale).dp)
        val keyShape = dialPadShapeFor(
            settings.dialPadShape,
            minOf(pKeyW.value, pKeyH.value),
            corner
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .clip(sheetShape)
                .background(sheetBg)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(listOf(sheetTopRim, Color.Transparent)),
                    shape = sheetShape
                )
                .padding(top = (4f * scale).coerceAtLeast(3f).dp, bottom = (8f * scale).coerceAtLeast(6f).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((16f * scale).coerceAtLeast(10f).dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width((34f * scale).coerceAtLeast(16f).dp)
                        .height((3.5f * scale).coerceAtLeast(2f).dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.subtle.copy(alpha = 0.42f))
                )
            }
            if (showOp) {
                Text(
                    operatorName,
                    fontSize = maxOf(7.5f, 10f * scale).sp,
                    color = palette.subtle,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = (16f * scale).dp)
                )
            }
            if (showNumber) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = (14f * scale).dp, vertical = (2f * scale).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        "123",
                        fontSize = maxOf(11f, 24f * scale).sp,
                        fontWeight = fontWeight,
                        fontFamily = fontFamily,
                        color = palette.digit,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(2.dp))
                    Box(
                        modifier = Modifier
                            .width(1.5.dp)
                            .height(maxOf(10f, 18f * scale).dp)
                            .background(accent)
                    )
                }
            }
            if (showSuggestion) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = (14f * scale).coerceAtLeast(6f).dp, vertical = 1.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painterResource(R.drawable.ic_shield),
                        contentDescription = null,
                        tint = palette.subtle,
                        modifier = Modifier.size(9.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Hold 2–9 for speed dial · 100% offline",
                        fontSize = 8.sp,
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
                            Box(
                                modifier = Modifier.shadow(
                                    elevation = if (scale > 0.45f) visual.shadowElevation else 0.dp,
                                    shape = keyShape,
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
                                    keyColor = visual.keyColor,
                                    size = pKeyH,
                                    width = pKeyW,
                                    digitSize = pDigit,
                                    shape = keyShape,
                                    showLetters = showLetters,
                                    haptic = false,
                                    letterSize = pLetter,
                                    borderColor = visual.borderColor,
                                    digitFontFamily = fontFamily,
                                    digitFontWeight = fontWeight,
                                    onClick = {},
                                    onLongClick = {}
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height((6f * scale).coerceAtLeast(4f).dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = (18f * scale).coerceAtLeast(10f).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sideBtn = (34f * scale).coerceAtLeast(20f).dp
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(sideBtn)
                            .clip(CircleShape)
                            .background(palette.digit.copy(alpha = if (isDark) 0.08f else 0.06f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_contacts),
                            contentDescription = null,
                            tint = palette.subtle,
                            modifier = Modifier.size(sideBtn * 0.48f)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width((96f * scale).coerceAtLeast(52f).dp)
                        .height((36f * scale).coerceAtLeast(22f).dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.callEnabled),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_call),
                        contentDescription = "Call preview",
                        tint = palette.callIcon,
                        modifier = Modifier.size((20f * scale).coerceAtLeast(11f).dp)
                    )
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(sideBtn)
                            .clip(CircleShape)
                            .background(palette.backspace.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_round_backspace_24),
                            contentDescription = "Backspace preview",
                            tint = palette.backspace,
                            modifier = Modifier.size(sideBtn * 0.48f)
                        )
                    }
                }
            }
        }
    }
}
