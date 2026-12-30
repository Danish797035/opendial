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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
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
import com.danish.opendial.util.DialPadLayout
import com.danish.opendial.util.DialPadResize
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.T9Matcher
import kotlin.math.roundToInt

/**
 * Dock look: a single rounded popup panel with the typed number, a red backspace,
 * borderless digits and a green circular call button sitting in a curved notch at the
 * bottom. Tapping outside closes it; the top handle resizes the keys and the pad never
 * moves when dragged.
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
                // Wrapper: compact card plus room for the call button in its bottom notch.
                Box(
                    modifier = Modifier
                        .width(popupWidth)
                        .heightIn(max = maxPopupHeight)
                        .padding(bottom = 30.dp)
                ) {
                    val panelShape = remember { DockPadShape(cornerDp = 30f, notchRadiusDp = 40f) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(if (systemDark) 0.dp else 10.dp, panelShape, clip = false)
                            .clip(panelShape)
                            .background(palette.panel)
                            .border(1.dp, palette.panelBorder, panelShape)
                            .clickable(
                                interactionSource = blockTaps,
                                indication = null,
                                onClick = {}
                            )
                            .padding(top = 2.dp)
                    ) {
                        // Compact top row inside the popup: shortcuts + centred resize handle.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RoundIconSurface(
                                    icon = if (callEnabled) R.drawable.ic_person_add else R.drawable.ic_contacts,
                                    desc = if (callEnabled) "Add to contacts" else "Contacts",
                                    bg = palette.subtle.copy(alpha = 0.08f),
                                    tint = palette.subtle,
                                    border = Color.Transparent,
                                    shadowDp = 0.dp,
                                    size = 32.dp,
                                    iconSize = 16.dp,
                                    onClick = {
                                        if (callEnabled) PhoneUtils.addToContacts(context, draft) else onOpenContacts()
                                    }
                                )
                                Spacer(Modifier.weight(1f))
                                RoundIconSurface(
                                    icon = R.drawable.ic_style,
                                    desc = "Customize dial pad",
                                    bg = palette.subtle.copy(alpha = 0.08f),
                                    tint = palette.subtle,
                                    border = Color.Transparent,
                                    shadowDp = 0.dp,
                                    size = 32.dp,
                                    iconSize = 16.dp,
                                    onClick = { showCustomize = true }
                                )
                                Spacer(Modifier.width(2.dp))
                                RoundIconSurface(
                                    icon = R.drawable.ic_settings,
                                    desc = "Dial pad settings",
                                    bg = palette.subtle.copy(alpha = 0.08f),
                                    tint = palette.subtle,
                                    border = Color.Transparent,
                                    shadowDp = 0.dp,
                                    size = 32.dp,
                                    iconSize = 16.dp,
                                    onClick = onOpenSettings
                                )
                            }
                            // Top handle: drag up to grow, drag down to shrink. The pad stays fixed.
                            DialPadResizeHandle(
                                resizing = resizing,
                                keySize = keySize,
                                handleColor = palette.subtle,
                                textColor = palette.digit,
                                modifier = Modifier.then(resizeModifier)
                            )
                        }
                        if (operatorName.isNotBlank()) {
                            Text(
                                operatorName,
                                fontSize = 10.sp,
                                color = palette.subtle,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(scrollState)
                        ) {
                            Spacer(Modifier.height(2.dp))

                            if (settings.dialPadShowNumberCard) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { copyNumber() },
                                        enabled = draft.isNotBlank(),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            painterResource(R.drawable.ic_content_copy_fill),
                                            contentDescription = "Copy number",
                                            tint = if (draft.isNotBlank()) palette.digit.copy(alpha = 0.7f)
                                            else palette.subtle.copy(alpha = 0.32f),
                                            modifier = Modifier.size(16.dp)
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
                                                color = palette.subtle.copy(alpha = 0.72f),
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
                                                    color = palette.digit,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(Modifier.width(2.dp))
                                                BlinkingCursor(color = palette.digit, height = 22.dp)
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { if (vm.dialDraft.isNotEmpty()) vm.dialDraft = vm.dialDraft.dropLast(1) },
                                        enabled = draft.isNotEmpty(),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            painterResource(R.drawable.ic_round_backspace_24),
                                            contentDescription = "Delete digit",
                                            tint = if (draft.isNotEmpty()) palette.backspace
                                            else palette.subtle.copy(alpha = 0.32f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            } else if (draft.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp),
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
                                            color = palette.digit,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        BlinkingCursor(color = palette.digit, height = 22.dp)
                                    }
                                    IconButton(
                                        onClick = { if (vm.dialDraft.isNotEmpty()) vm.dialDraft = vm.dialDraft.dropLast(1) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            painterResource(R.drawable.ic_round_backspace_24),
                                            contentDescription = "Delete digit",
                                            tint = palette.backspace,
                                            modifier = Modifier.size(20.dp)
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
                                    matchTag = matchedTag,
                                    extraMatches = extraMatches,
                                    onCallContact = { contact ->
                                        PhoneUtils.call(context, contact.number)
                                        vm.dialDraft = ""
                                        onBack()
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 1.dp)
                                )
                            }

                            Spacer(Modifier.height(2.dp))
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
                                        bottom = (42 + bottomPad).dp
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
                                                    digitColor = palette.digit,
                                                    letterColor = palette.letter,
                                                    accentColor = palette.digit,
                                                    keyColor = keyVisual.keyColor,
                                                    size = effectiveKeySize.dp,
                                                    digitSize = digitSize,
                                                    shape = keyShape,
                                                    showLetters = settings.dialPadShowLetters,
                                                    haptic = settings.dialPadHaptic,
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
                    // Material style call button nestled in the bottom notch.
                    DialPadCallButton(
                        size = 64.dp,
                        shape = CircleShape,
                        enabled = callEnabled,
                        background = palette.callEnabled,
                        disabledBackground = palette.callDisabled,
                        iconTint = palette.callIcon,
                        disabledIconTint = palette.callDisabledIcon,
                        elevation = 10.dp,
                        iconSize = 28.dp,
                        onClick = { callDraft() },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 30.dp)
                    )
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
    val keySize = settings.dialPadKeySize.coerceIn(DialPadResize.MIN_KEY, DialPadResize.MAX_KEY)
    val digitSize = settings.dialPadDigitSize.coerceIn(DialPadResize.MIN_DIGIT, DialPadResize.MAX_DIGIT)
    val letterSize = settings.dialPadLetterSize.coerceIn(DialPadResize.MIN_LETTER, DialPadResize.MAX_LETTER)
    val rowGap = settings.dialPadGap.coerceIn(0, 24)
    val columnGap = settings.dialPadColumnGap.coerceIn(0, 24)
    val sidePad = settings.dialPadSidePadding.coerceIn(0, 40)
    val topPad = settings.dialPadTopPadding.coerceIn(0, 40)
    val bottomPad = settings.dialPadBottomPadding.coerceIn(0, 40)
    val corner = settings.dialPadCorner.coerceIn(8, 50)
    val verticalPos = settings.dialPadVerticalPosition.coerceIn(0, 100)
    val showNumber = settings.dialPadShowNumberCard
    val showSuggestion = settings.dialPadShowSuggestion
    val showOp = showOperator && operatorName.isNotBlank()
    val showLetters = settings.dialPadShowLetters
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val metrics = DialPadLayout.metrics(keySize, screenWidthDp, sidePad, columnGap)
    val effKey = metrics.keySize.toFloat()
    val visual = dockKeyVisual(settings.dialPadKeyStyle, palette)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(palette.pageTop, palette.pageBottom)))
    ) {
        val availableW = (maxWidth.value - 56f).coerceAtLeast(120f)
        val contentWidth = metrics.gridWidthDp.coerceAtLeast(1f)
        val widthScale = (availableW / contentWidth).coerceIn(0.28f, 0.78f)
        val fixed = 40f + (if (showOp) 12f else 0f) + (if (showNumber) 34f else 0f) +
            (if (showSuggestion) 22f else 0f) + 32f
        val variable = 2f * effKey + rowGap + topPad + bottomPad + 42f
        val heightScale = if (constraints.hasBoundedHeight) {
            ((maxHeight.value - 14f) / (fixed + variable).coerceAtLeast(1f)).coerceIn(0.22f, 0.78f)
        } else {
            0.78f
        }
        val scale = minOf(widthScale, heightScale).coerceAtLeast(0.22f)

        val cardW = (metrics.widthDp * scale).dp
        val pKey = (effKey * scale).dp
        val pDigit = (digitSize * scale).roundToInt().coerceAtLeast(6).sp
        val pLetter = (letterSize * scale).roundToInt().coerceAtLeast(5).sp
        val pRowGap = (rowGap * scale).dp
        val pColGap = (columnGap * scale).dp
        val pSide = (sidePad * scale).dp
        val pTop = (topPad * scale).dp
        val pBottom = ((42f + bottomPad) * scale).dp
        val buttonSize = (64f * scale).dp
        val buttonOverlap = (30f * scale).dp
        val shape = remember(scale) { DockPadShape(cornerDp = 30f * scale, notchRadiusDp = 40f * scale) }
        val keyShape = dialPadShapeFor(settings.dialPadShape, pKey.value, corner)
        val extraTop = (verticalPos / 100f * 8f).dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 5.dp + extraTop),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(cardW)
                    .padding(bottom = buttonOverlap)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(palette.panel)
                        .border(1.dp, palette.panelBorder, shape)
                        .padding(top = (2f * scale).dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((26f * scale).coerceAtLeast(11f).dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width((36f * scale).coerceAtLeast(14f).dp)
                                .height((4f * scale).coerceAtLeast(2f).dp)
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
                                .padding(horizontal = (10f * scale).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(Modifier.width((24f * scale).dp))
                            Text(
                                "123",
                                fontSize = maxOf(10f, 22f * scale).sp,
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
                                modifier = Modifier.size((20f * scale).coerceAtLeast(10f).dp)
                            )
                        }
                    }
                    if (showSuggestion) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = (14f * scale).coerceAtLeast(6f).dp, vertical = 1.dp),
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
                                "Offline calling · no internet needed",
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
                                            elevation = if (scale > 0.5f) visual.shadowElevation else 0.dp,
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
                                            accentColor = palette.digit,
                                            keyColor = visual.keyColor,
                                            size = pKey,
                                            digitSize = pDigit.value.roundToInt(),
                                            shape = keyShape,
                                            showLetters = showLetters,
                                            haptic = false,
                                            letterSize = pLetter.value.roundToInt(),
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
                        modifier = Modifier.size((28f * scale).coerceAtLeast(10f).dp)
                    )
                }
            }
        }
    }
}
