package com.danish.opendial.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.data.DialCountries
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.util.PhoneUtils

/**
 * Full-screen Dial Pad styled after the reference layout: header, offline country
 * selector, number card with copy/backspace row, suggestion row, soft rounded keys
 * and a pill call button with a square secondary action.
 */
@Composable
fun DialPadScreen(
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

    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val pageTop = if (dark) MaterialTheme.colorScheme.background else Color(0xFFFDFDFF)
    val pageBottom = if (dark) MaterialTheme.colorScheme.surfaceContainer else Color(0xFFF1F5FE)
    val cardBg = if (dark) Color(0xFF1C1F26) else Color.White
    val cardBorder = if (dark) Color.White.copy(alpha = 0.07f) else Color(0xFFE7EDF9)
    val digitColor = if (dark) Color(0xFFF3F4F6) else Color(0xFF111827)
    val letterColor = if (dark) Color(0xFF9AA3B2) else Color(0xFF98A2B3)
    val subtleText = if (dark) Color(0xFF9AA3B2) else Color(0xFF6B7280)
    val topBtnBg = if (dark) Color(0xFF20242D) else Color.White
    val keyBg = cardBg

    var showCountryPicker by remember { mutableStateOf(false) }
    val country = DialCountries.byIso(vm.uiPrefs.dialCountry)
    val dpSettings = vm.custom.settings
    val keySize = dpSettings.dialPadKeySize.coerceIn(56, 88)
    val digitSize = dpSettings.dialPadDigitSize.coerceIn(20, 38)
    val keyGap = dpSettings.dialPadGap.coerceIn(4, 18)
    val keyShape = dialPadShapeFor(dpSettings.dialPadShape, keySize.toFloat())
    val callEnabled = draft.isNotBlank()

    val operatorName = if (!vm.uiPrefs.showOperator) "" else remember(dark) {
        try {
            val tm = context.getSystemService(android.telephony.TelephonyManager::class.java)
            tm?.networkOperatorName.orEmpty().ifBlank { tm?.simOperatorName.orEmpty() }
        } catch (_: Exception) {
            ""
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(pageTop, pageBottom)))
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
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundIconSurface(
                    icon = R.drawable.ic_arrow_back,
                    desc = "Back",
                    bg = topBtnBg,
                    tint = subtleText,
                    border = cardBorder,
                    shadowDp = if (dark) 0.dp else 2.dp,
                    onClick = onBack
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    "Dial Pad",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = digitColor,
                    letterSpacing = (-0.2).sp
                )
                Spacer(Modifier.weight(1f))
                RoundIconSurface(
                    icon = R.drawable.ic_settings,
                    desc = "Dial pad settings",
                    bg = topBtnBg,
                    tint = subtleText,
                    border = cardBorder,
                    shadowDp = if (dark) 0.dp else 2.dp,
                    onClick = onOpenSettings
                )
            }

            // ---- Country selector --------------------------------------------
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showCountryPicker = true }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(country.flag, fontSize = 20.sp)
                Spacer(Modifier.width(10.dp))
                Text(
                    country.name,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = digitColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    painterResource(R.drawable.ic_expand_more_22px),
                    contentDescription = "Change country",
                    tint = subtleText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "${country.dialCode} · Offline",
                    fontSize = 11.5.sp,
                    color = subtleText,
                    maxLines = 1
                )
            }

            // ---- Scrollable middle: number card + suggestion + keys ----------
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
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

                // Soft dial keys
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
                        .padding(top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(keyGap.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    keys.chunked(3).forEach { rowKeys ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(keyGap.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowKeys.forEach { (digit, letters, badge) ->
                                Box(
                                    modifier = Modifier.shadow(
                                        elevation = if (dark) 0.dp else 3.dp,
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
                                        keyColor = keyBg,
                                        size = keySize.dp,
                                        digitSize = digitSize,
                                        shape = keyShape,
                                        showLetters = dpSettings.dialPadShowLetters,
                                        haptic = dpSettings.dialPadHaptic,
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

            // ---- Bottom actions: call pill + contacts / add contact ----------
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(98.dp)
                        .height(48.dp)
                        .shadow(if (callEnabled) 9.dp else 0.dp, RoundedCornerShape(50), clip = false)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (callEnabled) accent
                            else if (dark) Color(0xFF262A33) else Color(0xFFD9E6FC)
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
                        tint = if (callEnabled) onAccent else if (dark) letterColor else Color(0xFF9DB0D0),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(if (dark) 0.dp else 3.dp, RoundedCornerShape(16.dp), clip = false)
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
    }

    if (showCountryPicker) {
        AlertDialog(
            onDismissRequest = { showCountryPicker = false },
            title = { Text("Select country") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    DialCountries.all.forEach { c ->
                        val selected = c.iso.equals(country.iso, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    vm.updateUiPrefs { it.copy(dialCountry = c.iso) }
                                    if (vm.dialDraft.isBlank()) vm.dialDraft = c.dialCode
                                    showCountryPicker = false
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(c.flag, fontSize = 20.sp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                c.name,
                                fontSize = 15.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) accent else digitColor,
                                modifier = Modifier.weight(1f)
                            )
                            Text(c.dialCode, fontSize = 13.sp, color = subtleText)
                            if (selected) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    painterResource(R.drawable.ic_check),
                                    contentDescription = "Selected",
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCountryPicker = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun BlinkingCursor(color: Color) {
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
            .height(28.dp)
            .background(color.copy(alpha = alpha))
    )
}

@Composable
private fun RoundIconSurface(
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
