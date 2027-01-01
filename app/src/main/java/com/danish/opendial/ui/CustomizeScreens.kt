package com.danish.opendial.ui

import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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
import com.danish.opendial.data.BackgroundType
import com.danish.opendial.data.CallGroup
import com.danish.opendial.data.CallProfile
import com.danish.opendial.data.ContactCustom
import com.danish.opendial.ui.components.CallBackgroundView
import com.danish.opendial.ui.components.ConfirmDialog
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.ui.components.ContactPickerDialog
import com.danish.opendial.ui.components.EmptyState
import com.danish.opendial.ui.components.MultiContactPickerDialog
import com.danish.opendial.ui.components.RadioRow
import com.danish.opendial.ui.components.SettingRow
import com.danish.opendial.ui.components.SwitchRow
import com.danish.opendial.ui.components.TextEntryDialog
import com.danish.opendial.ui.components.TopBar
import com.danish.opendial.ui.components.wallpaperById
import com.danish.opendial.util.AnimatedThemeCatalog
import com.danish.opendial.util.AnswerGestureResolve
import com.danish.opendial.util.AppIcons
import com.danish.opendial.util.PhoneUtils
import java.io.File

// ---- shared helpers ------------------------------------------------------

data class AnswerStyleInfo(
    val id: String,
    val label: String,
    val description: String,
    @DrawableRes val icon: Int
)

val AnswerStyles = listOf(
    AnswerStyleInfo("two_button", "Two button", "Classic decline and answer buttons", R.drawable.ic_call),
    AnswerStyleInfo("swipe_up", "Swipe up", "Swipe up to answer, swipe down to decline", R.drawable.ic_call_received),
    AnswerStyleInfo("glide", "Glide", "Slide the glass handle right to answer", R.drawable.ic_style),
    AnswerStyleInfo("simple_you", "Simple you", "Minimal white knob with swipe up/down hints", R.drawable.ic_person),
    AnswerStyleInfo("glow", "Glow light", "Dark pulsing rings around the white answer button", R.drawable.ic_auto_awesome),
    AnswerStyleInfo("aura", "Aura", "Soft animated aura with round buttons", R.drawable.ic_mood),
    AnswerStyleInfo("classic", "Classic", "Round buttons with labels", R.drawable.ic_call_end),
    AnswerStyleInfo("material", "Material", "Filled Material style buttons", R.drawable.ic_palette),
    AnswerStyleInfo("compact", "Compact", "Small controls for one-hand use", R.drawable.ic_call_made),
    AnswerStyleInfo("banner", "Banner", "Glass pill with Decline, answer circle and quick replies", R.drawable.ic_grid_view),
    AnswerStyleInfo("fullscreen", "Fullscreen", "Edge-to-edge controls over the background", R.drawable.ic_wallpaper),
    AnswerStyleInfo("google", "Google Dialer", "Material 3 Expressive screen · drag the white knob right to answer, left to decline", R.drawable.ic_apps),
    AnswerStyleInfo("liquid_glass", "Liquid Glass", "Shimmering glass Answer and Decline pills", R.drawable.ic_auto_awesome),
    AnswerStyleInfo("slider", "Slider", "Slide the glass bar right to answer, left to decline", R.drawable.ic_call_made),
    AnswerStyleInfo("iphone", "iPhone", "Blurred wallpaper, Remind Me / Message and slide to answer", R.drawable.ic_call),
    AnswerStyleInfo("infinix", "Infinix XOS", "Glow Space bokeh blur with frosted glass Decline and Answer circles", R.drawable.ic_auto_awesome),
    AnswerStyleInfo("nothing", "Nothing OS", "Black monochrome screen, dot-matrix name and swipe up to answer", R.drawable.ic_call_received)
)

fun answerStyleLabel(id: String): String = AnswerStyles.firstOrNull { it.id == id }?.label ?: "Two button"

data class AnswerGestureInfo(
    val id: String,
    val label: String,
    val description: String,
    @DrawableRes val icon: Int
)

val AnswerGestures = listOf(
    AnswerGestureInfo(
        "style", "Match answering style",
        "Button styles use tap buttons; swipe styles use swipe up / down",
        R.drawable.ic_style
    ),
    AnswerGestureInfo(
        "buttons", "Tap buttons",
        "Classic Decline and Answer buttons (for any answering style)",
        R.drawable.ic_call
    ),
    AnswerGestureInfo(
        "swipe_up", "Swipe up",
        "Swipe up to answer · swipe down to decline",
        R.drawable.ic_expand_less_22px
    ),
    AnswerGestureInfo(
        "swipe_right", "Swipe right",
        "Swipe right to answer · swipe left to decline",
        R.drawable.ic_call_made
    ),
    AnswerGestureInfo(
        "swipe_left", "Swipe left",
        "Swipe left to answer · swipe right to decline",
        R.drawable.ic_call_received
    ),
    AnswerGestureInfo(
        "swipe_any", "Any direction",
        "Swipe up or right to answer · down or left to decline",
        R.drawable.swipe_fill
    ),
    AnswerGestureInfo(
        "swipe_up_only", "Slide up + Decline button",
        "Swipe up to answer, tap the red Decline button to reject",
        R.drawable.ic_call_end
    )
)

fun answerGestureLabel(id: String): String = AnswerGestures.firstOrNull { it.id == id }?.label ?: "Match answering style"

/** Grouped Material sections shown on the Call pick gesture screen. */
internal data class AnswerGestureGroup(val title: String, val ids: List<String>)

internal val AnswerGestureGroups = listOf(
    AnswerGestureGroup("AUTOMATIC", listOf("style")),
    AnswerGestureGroup("TAP", listOf("buttons")),
    AnswerGestureGroup("SWIPE GESTURES", listOf("swipe_up", "swipe_right", "swipe_left", "swipe_any")),
    AnswerGestureGroup("HYBRID", listOf("swipe_up_only"))
)

/** Material accent colour for each call-pick gesture card (works on light and dark themes). */
internal fun answerGestureAccent(id: String): Color = when (id) {
    "style" -> Color(0xFF7C3AED) // violet
    "buttons" -> Color(0xFF0D9488) // teal
    "swipe_up" -> Color(0xFF16A34A) // green
    "swipe_right" -> Color(0xFF2563EB) // blue
    "swipe_left" -> Color(0xFF0891B2) // cyan
    "swipe_any" -> Color(0xFFD97706) // amber
    "swipe_up_only" -> Color(0xFFDB2777) // pink
    else -> Color(0xFF6366F1)
}

fun dialPadShapeLabel(id: String): String = when (id) {
    "circle" -> "Circle"
    "square" -> "Square"
    else -> "Rounded"
}

fun profileActionLabel(action: String): String = when (action) {
    "reject_unknown" -> "Reject unknown callers"
    "reject_all" -> "Reject all calls"
    else -> "No rejection"
}

fun backgroundSummary(type: BackgroundType, path: String?): String = when {
    type == BackgroundType.NONE || path.isNullOrBlank() -> "Default"
    type == BackgroundType.GRADIENT && AnimatedThemeCatalog.isAnimated(path) ->
        "Live: ${AnimatedThemeCatalog.labelFor(path)}"
    type == BackgroundType.GRADIENT -> "Built-in: ${wallpaperById(path)?.label ?: "Gradient"}"
    type == BackgroundType.IMAGE -> "Image"
    else -> "Video"
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp)
    )
}

@Composable
private fun InfoCard(text: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
        )
    }
}

// ---- Customize call screen ----------------------------------------------

@Composable
fun CustomizeCallScreenScreen(
    vm: DialerViewModel,
    onBack: () -> Unit,
    onOpenGroups: () -> Unit,
    onOpenProfiles: () -> Unit,
    onRequestCallScreening: () -> Unit
) {
    val context = LocalContext.current
    val settings = vm.custom.settings
    var draftBlur by remember(settings.blurRadius) { mutableStateOf(settings.blurRadius.toFloat()) }
    var draftTint by remember(settings.tintPercent) { mutableStateOf(settings.tintPercent.toFloat()) }
    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var pendingContact by remember { mutableStateOf<String?>(null) }
    var pendingPickerForContact by remember { mutableStateOf(false) }
    var showContactPicker by remember { mutableStateOf(false) }
    var cropImageUri by remember { mutableStateOf<Uri?>(null) }
    var trimAudioUri by remember { mutableStateOf<Uri?>(null) }

    val cropPickLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) cropImageUri = uri }
    val trimPickLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) trimAudioUri = uri }

    cropImageUri?.let { uri ->
        PortraitCropDialog(
            sourceUri = uri,
            onSaved = { file ->
                vm.setBackgroundFromUri(Uri.fromFile(file), BackgroundType.IMAGE)
                cropImageUri = null
            },
            onDismiss = { cropImageUri = null }
        )
    }
    trimAudioUri?.let { uri ->
        RingtoneTrimmerDialog(
            sourceUri = uri,
            onTrimmed = { file ->
                vm.setDefaultRingtone(Uri.fromFile(file))
                trimAudioUri = null
            },
            onDismiss = { trimAudioUri = null }
        )
    }

    val bg = vm.background
    val customized = vm.custom.contacts.filter { it.hasBackground }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Customize call screen", onBack = onBack)

        // Sticky live preview: blur and tint update here while the sliders move below.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .heightIn(max = 176.dp)
                .height(176.dp)
                .clip(RoundedCornerShape(18.dp))
        ) {
            CallBackgroundView(
                path = bg.path,
                type = bg.type,
                modifier = Modifier.fillMaxSize(),
                allowVideo = false,
                blurRadius = draftBlur.toInt(),
                tintPercent = draftTint.toInt(),
                wallpaperId = if (bg.type == BackgroundType.GRADIENT) bg.path else null
            )
            // Mini call overlay stays sharp on top of the blurred / tinted background.
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("M", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                Spacer(Modifier.height(4.dp))
                Text("Mom", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text("Incoming call…", color = Color.White.copy(alpha = 0.80f), fontSize = 11.sp)
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(40.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(Color(0xFFE53935)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_call_end), contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                }
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(Color(0xFF439546)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_call), contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                }
            }
            Text(
                "Live preview · ${backgroundSummary(bg.type, bg.path)} · Blur ${draftBlur.toInt()} · Tint ${draftTint.toInt()}%",
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp)
        ) {
            item(key = "bg_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { pickerTarget = "default" },
                        modifier = Modifier.weight(1f)
                    ) { Text("Change background") }
                    if (bg.type != BackgroundType.NONE) {
                        OutlinedButton(onClick = { vm.removeBackground() }) { Text("Remove") }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            try {
                                cropPickLauncher.launch(arrayOf("image/*"))
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, "No file picker app available", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Crop 9:16 photo") }
                    OutlinedButton(
                        onClick = {
                            try {
                                trimPickLauncher.launch(arrayOf("audio/*"))
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, "No file picker app available", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Trim ringtone") }
                }

                SectionTitle("Call groups")
                SettingRow(
                    title = "Backgrounds for groups",
                    subtitle = "${vm.custom.groups.size} group(s) · assign one background and ringtone to many contacts",
                    iconRes = R.drawable.ic_groups,
                    onClick = onOpenGroups
                )
                SectionTitle("Time profiles")
                SettingRow(
                    title = "Backgrounds by time & day",
                    subtitle = "${vm.custom.profiles.size} profile(s) · active ${vm.custom.profiles.count { it.enabled }} · can also reject calls",
                    iconRes = R.drawable.ic_schedule,
                    onClick = onOpenProfiles
                )

                SectionTitle("Assigned contacts")
            }
            if (customized.isEmpty()) {
                item(key = "cust_empty") {
                    Text(
                        "No contact has a custom call screen yet. Pick a contact below to give them their own background, ringtone or video ringtone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
            } else {
                itemsIndexed(customized, key = { idx, c -> "cust_${idx}_${c.number}" }) { _, custom ->
                    val contact = vm.findContact(custom.number)
                    SettingRow(
                        title = contact?.name ?: custom.number,
                        subtitle = listOf(
                            backgroundSummary(custom.backgroundType, custom.backgroundPath),
                            if (custom.hasRingtone) "custom ringtone" else null,
                            if (custom.hasVideoRingtone) "video ringtone" else null
                        ).filterNotNull().joinToString(" · "),
                        iconRes = R.drawable.ic_wallpaper,
                        onClick = {
                            pendingContact = custom.number
                            pendingPickerForContact = true
                        },
                        trailing = {
                            IconButton(onClick = { vm.removeContactBackground(custom.number) }) {
                                Icon(
                                    painterResource(R.drawable.ic_close),
                                    contentDescription = "Remove background",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                }
            }
            item(key = "cust_options") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showContactPicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(painterResource(R.drawable.ic_person_add), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Assign background to a contact")
                    }
                }

                SectionTitle("Call screen options")
                SwitchRow(
                    title = "Show full-screen call screen",
                    subtitle = "Off = incoming and active calls only show the notification",
                    iconRes = R.drawable.ic_call,
                    checked = settings.callScreenEnabled,
                    onCheckedChange = { checked -> vm.updateSettings { it.copy(callScreenEnabled = checked) } }
                )
                SwitchRow(
                    title = "Show add note",
                    subtitle = "Show the note button while a call is active",
                    iconRes = R.drawable.ic_notes,
                    checked = settings.showAddNotes,
                    onCheckedChange = { checked -> vm.updateSettings { it.copy(showAddNotes = checked) } }
                )
                SwitchRow(
                    title = "Show remind me",
                    subtitle = "Show the remind me button on incoming calls",
                    iconRes = R.drawable.ic_bell,
                    checked = settings.showRemindMe,
                    onCheckedChange = { checked -> vm.updateSettings { it.copy(showRemindMe = checked) } }
                )
                SwitchRow(
                    title = "Show full screen after answer",
                    subtitle = "Off = the call screen closes after answering and the call continues in the notification",
                    iconRes = R.drawable.ic_style,
                    checked = settings.showFullScreenAfterAnswer,
                    onCheckedChange = { checked -> vm.updateSettings { it.copy(showFullScreenAfterAnswer = checked) } }
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    Text(
                        "Background blur · ${draftBlur.toInt()}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Slider(
                        value = draftBlur,
                        onValueChange = { draftBlur = it },
                        onValueChangeFinished = {
                            vm.updateSettings { it.copy(blurRadius = draftBlur.toInt()) }
                        },
                        valueRange = 0f..25f,
                        steps = 24
                    )
                    Text(
                        "Background tint · ${draftTint.toInt()}%",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Slider(
                        value = draftTint,
                        onValueChange = { draftTint = it },
                        onValueChangeFinished = {
                            vm.updateSettings { it.copy(tintPercent = draftTint.toInt()) }
                        },
                        valueRange = 0f..80f
                    )
                    Text(
                        "Blur and tint apply to images and videos on the call screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!vm.isCallScreeningRole) {
                    InfoCard("Tip: time profiles can reject unknown or all callers. Grant OpenDial call screening access to enable automatic rejection.")
                    Row(Modifier.padding(horizontal = 16.dp)) {
                        OutlinedButton(onClick = onRequestCallScreening) { Text("Grant call screening access") }
                    }
                }
            }
        }
    }

    if (showContactPicker) {
        ContactPickerDialog(
            contacts = vm.contacts,
            title = "Assign call screen to contact",
            onPick = { contact ->
                showContactPicker = false
                pendingContact = contact.number
                pendingPickerForContact = true
            },
            onDismiss = { showContactPicker = false }
        )
    }

    when (pickerTarget) {
        "default" -> BackgroundPickerDialog(
            title = "Default call screen background",
            currentType = bg.type,
            currentPath = bg.path,
            onPickGradient = { id -> vm.setDefaultGradient(id) },
            onPickMedia = { uri, type -> vm.setBackgroundFromUri(uri, type) },
            onRemove = { vm.removeBackground() },
            onDismiss = { pickerTarget = null }
        )
    }

    if (pendingPickerForContact && pendingContact != null) {
        val number = pendingContact!!
        val normalized = PhoneUtils.normalize(number)
        val custom = vm.custom.contacts.firstOrNull { it.number == normalized }
        BackgroundPickerDialog(
            title = "Background for ${vm.contactName(number) ?: number}",
            currentType = custom?.backgroundType ?: BackgroundType.NONE,
            currentPath = custom?.backgroundPath,
            onPickGradient = { id -> vm.setContactGradient(number, id) },
            onPickMedia = { uri, type -> vm.setContactBackground(number, uri, type) },
            onRemove = { vm.removeContactBackground(number) },
            onDismiss = {
                pendingPickerForContact = false
                pendingContact = null
            }
        )
    }
}

// ---- Personalize ---------------------------------------------------------

@Composable
fun PersonalizeScreen(
    vm: DialerViewModel,
    onBack: () -> Unit,
    onOpenAnswerStyles: () -> Unit,
    onOpenAnswerGesture: () -> Unit,
    onOpenDialPad: () -> Unit,
    onOpenAppIcon: () -> Unit
) {
    val settings = vm.custom.settings
    var showRingtonePicker by remember { mutableStateOf(false) }
    var showWaitingDialog by remember { mutableStateOf(false) }
    val waitingLabel = when (settings.callWaitingSound) {
        "beep" -> "Beep"
        "vibrate" -> "Vibrate"
        "silent" -> "Silent"
        else -> "Default"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Personalize", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            LivePreviewCard(
                label = "Live preview · ${answerStyleLabel(settings.answerStyle)} · ${AnswerGestureResolve.label(settings.answerGesture, settings.answerStyle)}",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                IncomingCallPreview(style = settings.answerStyle, gesture = settings.answerGesture)
            }
            SettingRow(
                title = "Answering style",
                subtitle = answerStyleLabel(settings.answerStyle),
                iconRes = R.drawable.ic_style,
                onClick = onOpenAnswerStyles
            )
            SettingRow(
                title = "Call pick gesture",
                subtitle = answerGestureLabel(settings.answerGesture),
                iconRes = R.drawable.swipe_fill,
                onClick = onOpenAnswerGesture
            )
            SettingRow(
                title = "Dial pad customization",
                subtitle = "${settings.dialPadKeySize} dp keys · ${dialPadShapeLabel(settings.dialPadShape)} · " +
                    "${settings.dialPadGap}/${settings.dialPadColumnGap} dp spacing · " +
                    (if (settings.dialPadShowLetters) "letters on" else "letters off"),
                iconRes = R.drawable.dialpad_fill_pref,
                onClick = onOpenDialPad
            )
            SettingRow(
                title = "App icon",
                subtitle = AppIcons.option(settings.appIcon).label,
                iconRes = R.drawable.ic_apps,
                onClick = onOpenAppIcon
            )
            SwitchRow(
                title = "App ringer",
                subtitle = "Play custom contact ringtones, video ringtone audio and the default app ringtone from OpenDial",
                iconRes = R.drawable.ic_music_note,
                checked = settings.appRingerEnabled,
                onCheckedChange = { checked -> vm.updateSettings { it.copy(appRingerEnabled = checked) } }
            )
            SettingRow(
                title = "Default app ringtone",
                subtitle = settings.defaultRingtoneUri.takeIf { it.isNotBlank() }?.let { "Custom: ${File(it).name}" }
                    ?: "System default ringtone",
                iconRes = R.drawable.ic_music_note,
                onClick = { showRingtonePicker = true }
            )
            SettingRow(
                title = "Call waiting sound",
                subtitle = waitingLabel,
                iconRes = R.drawable.ic_volume_up,
                onClick = { showWaitingDialog = true }
            )
            SwitchRow(
                title = "Vibrate on connect",
                subtitle = "Short pulse when an outgoing call is answered (synced with Settings)",
                iconRes = R.drawable.ic_vibration,
                checked = vm.uiPrefs.vibrateOnConnect,
                onCheckedChange = { checked ->
                    vm.updateUiPrefs { it.copy(vibrateOnConnect = checked) }
                    vm.updateSettings { it.copy(vibrateOnAnswer = checked) }
                }
            )
            InfoCard("App ringer is local: OpenDial silences the system ringer only for calls that have a custom ringtone, then plays the chosen audio itself.")
        }
    }

    if (showRingtonePicker) {
        RingtonePickerDialog(
            title = "Default app ringtone",
            subtitle = "Used for callers without a contact, group or profile ringtone when App ringer is on.",
            mime = "audio/*",
            currentPath = settings.defaultRingtoneUri.takeIf { it.isNotBlank() },
            onPick = { uri -> vm.setDefaultRingtone(uri) },
            onRemove = { vm.setDefaultRingtone(null) },
            onDismiss = { showRingtonePicker = false }
        )
    }

    if (showWaitingDialog) {
        AlertDialog(
            onDismissRequest = { showWaitingDialog = false },
            title = { Text("Call waiting sound") },
            text = {
                Column {
                    listOf(
                        "default" to "Default",
                        "beep" to "Beep",
                        "vibrate" to "Vibrate",
                        "silent" to "Silent"
                    ).forEach { (value, label) ->
                        RadioRow(
                            title = label,
                            selected = settings.callWaitingSound == value,
                            onClick = {
                                vm.updateSettings { it.copy(callWaitingSound = value) }
                                showWaitingDialog = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWaitingDialog = false }) { Text("Close") }
            }
        )
    }
}

// ---- Answering styles ----------------------------------------------------

@Composable
fun AnsweringStylesScreen(vm: DialerViewModel, onBack: () -> Unit, onOpenGesture: () -> Unit) {
    val settings = vm.custom.settings
    val current = settings.answerStyle
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Answering style", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            LivePreviewCard(
                label = "Live preview · ${answerStyleLabel(current)} · ${AnswerGestureResolve.label(settings.answerGesture, current)}",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                IncomingCallPreview(style = current, gesture = settings.answerGesture)
            }
            SettingRow(
                title = "Call pick gesture",
                subtitle = if (settings.answerGesture == AnswerGestureResolve.STYLE_PICK_GESTURE) {
                    "Match answering style · each style uses its own pickup layout"
                } else {
                    answerGestureLabel(settings.answerGesture) +
                        " · overrides style layouts — tap a style to match it"
                },
                iconRes = R.drawable.swipe_fill,
                onClick = onOpenGesture
            )
            if (settings.answerGesture != AnswerGestureResolve.STYLE_PICK_GESTURE) {
                InfoCard(
                    "Call pick gesture \"${answerGestureLabel(settings.answerGesture)}\" is overriding the " +
                        "style layout in the live preview and incoming calls. Tap any style below to switch " +
                        "back to Match answering style and see that style's pickup layout."
                )
            }
            Text(
                "Choose how incoming calls look and how you answer them. Picking a style applies its own " +
                    "pickup layout and resets Call pick gesture to Match answering style. All ${AnswerStyles.size} styles are " +
                    "free and unlocked.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            AnswerStyles.forEach { style ->
                val selected = style.id == current
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clickable { vm.setAnswerStyle(style.id) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(style.icon),
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                style.label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                style.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        RadioButton(selected = selected, onClick = { vm.setAnswerStyle(style.id) })
                    }
                }
            }
        }
    }
}

// ---- Call pick gesture ---------------------------------------------------

/** Mobile-friendly Material card for one call-pick gesture option. */
@Composable
private fun GestureOptionCard(
    gesture: AnswerGestureInfo,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.95f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        animationSpec = tween(220),
        label = "gestureOptionBorder"
    )
    val iconTileShape = RoundedCornerShape(15.dp)
    val checkColor by animateColorAsState(
        targetValue = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        animationSpec = tween(220),
        label = "gestureOptionCheck"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = if (selected) 0.24f else 0.08f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (selected) 0.72f else 0.46f)
                    )
                ),
                shape
            )
            .border(if (selected) 1.6.dp else 1.dp, borderColor, shape)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(iconTileShape)
                .background(Brush.linearGradient(listOf(accent, lerp(accent, Color.Black, 0.30f))))
                .border(1.dp, Color.White.copy(alpha = 0.30f), iconTileShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(gesture.icon),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                gesture.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                gesture.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp
            )
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (selected) accent else Color.Transparent)
                .border(1.6.dp, checkColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun AnswerGestureScreen(vm: DialerViewModel, onBack: () -> Unit) {
    val settings = vm.custom.settings
    val current = settings.answerGesture
    val gesturesById = remember { AnswerGestures.associateBy { it.id } }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Call pick gesture", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            LivePreviewCard(
                label = "Live preview · ${answerGestureLabel(current)} · ${AnswerGestureResolve.label(current, settings.answerStyle)}",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                IncomingCallPreview(style = settings.answerStyle, gesture = current)
            }
            Text(
                "Choose how you pick up and reject incoming calls. The gesture works with every answering style — explicit gestures override a style's own swipe layout (tapping a style in Answering style switches back to Match answering style).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            AnswerGestureGroups.forEach { group ->
                val groupItems = group.ids.mapNotNull { gesturesById[it] }
                if (groupItems.isNotEmpty()) {
                    val groupAccent = answerGestureAccent(groupItems.first().id)
                    Row(
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(groupAccent)
                        )
                        Text(
                            group.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        groupItems.forEach { gesture ->
                            val selected = gesture.id == current
                            GestureOptionCard(
                                gesture = gesture,
                                selected = selected,
                                accent = answerGestureAccent(gesture.id),
                                onClick = { vm.updateSettings { it.copy(answerGesture = gesture.id) } }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            InfoCard("Tip: swipe gestures show a live hint on the incoming call screen. The threshold is about a third of the screen width, so accidental touches do not answer calls.")
        }
    }
}

// ---- App icon ------------------------------------------------------------

internal val IconPreviewColors: Map<String, List<Color>> = mapOf(
    "default" to listOf(Color(0xFFFF365A), Color(0xFFFF365A)),
    "black" to listOf(Color(0xFF111111), Color(0xFF111111)),
    "blue" to listOf(Color(0xFF2563EB), Color(0xFF2563EB)),
    "gradient" to listOf(Color(0xFFFF365A), Color(0xFF7C3AED)),
    "green" to listOf(Color(0xFF16A34A), Color(0xFF16A34A)),
    "ios" to listOf(Color(0xFF6B7280), Color(0xFF6B7280)),
    "kitkat" to listOf(Color(0xFFA4C639), Color(0xFFA4C639)),
    "kitty" to listOf(Color(0xFFFF8FBF), Color(0xFFFF8FBF)),
    "samsung" to listOf(Color(0xFF1428A0), Color(0xFF1428A0)),
    "whiteblue" to listOf(Color(0xFFF1F5FF), Color(0xFFF1F5FF)),
    "google" to listOf(Color(0xFFFFFFFF), Color(0xFFF1F3F4)),
    "pink" to listOf(Color(0xFFEC4899), Color(0xFFEC4899))
)

internal val IconGlyphRes: Map<String, Int> = mapOf(
    "default" to R.drawable.ic_icon_glyph_default,
    "black" to R.drawable.ic_icon_glyph_black,
    "blue" to R.drawable.ic_icon_glyph_blue,
    "gradient" to R.drawable.ic_icon_glyph_gradient,
    "green" to R.drawable.ic_icon_glyph_green,
    "ios" to R.drawable.ic_icon_glyph_ios,
    "kitkat" to R.drawable.ic_icon_glyph_kitkat,
    "kitty" to R.drawable.ic_icon_glyph_kitty,
    "samsung" to R.drawable.ic_icon_glyph_samsung,
    "whiteblue" to R.drawable.ic_icon_glyph_whiteblue,
    "google" to R.drawable.ic_icon_glyph_google,
    "pink" to R.drawable.ic_icon_glyph_pink
)

@Composable
fun AppIconScreen(vm: DialerViewModel, onBack: () -> Unit) {
    val current = vm.custom.settings.appIcon
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "App icon", onBack = onBack)
        val currentOption = AppIcons.option(current)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            LivePreviewCard(
                label = "Live preview · ${currentOption.label}",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                AppIconLivePreview(iconId = current, label = currentOption.label)
            }
            Text(
                "Pick any of the 12 icons. All icons are free. Some launchers take a few seconds (or a restart) to refresh the home-screen icon.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            AppIcons.options.chunked(3).forEach { rowOptions ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowOptions.forEach { option ->
                        val selected = option.id == current
                        val colors = IconPreviewColors[option.id] ?: IconPreviewColors["default"]!!
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surface
                                )
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { vm.applyAppIcon(option.id) }
                                .padding(vertical = 14.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Brush.linearGradient(colors)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painterResource(IconGlyphRes[option.id] ?: R.drawable.ic_icon_glyph_default),
                                    contentDescription = option.label,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(46.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                option.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                            if (selected) {
                                Text(
                                    "Selected",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    repeat(3 - rowOptions.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

// ---- Call status ---------------------------------------------------------

@Composable
fun CallStatusScreen(vm: DialerViewModel, onBack: () -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    var pendingEdit by remember { mutableStateOf<ContactCustom?>(null) }
    var pendingNumber by remember { mutableStateOf<String?>(null) }
    val withStatus = vm.custom.contacts.filter { it.hasStatus }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Call status", onBack = onBack)
        val sample = withStatus.firstOrNull()
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp)
        ) {
            item(key = "status_header") {
                LivePreviewCard(
                    label = if (sample != null) {
                        "Live preview · ${vm.contactName(sample.number) ?: sample.number}"
                    } else {
                        "Live preview · a contact's status on the call screen"
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    CallStatusLivePreview(emoji = sample?.statusEmoji.orEmpty(), text = sample?.statusText.orEmpty())
                }
                InfoCard("Give a contact an emoji and a short status. It shows on the call screen whenever they call. Everything stays on this phone.")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Button(
                        onClick = { showPicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(painterResource(R.drawable.ic_mood), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Set status for a contact")
                    }
                }
            }
            if (withStatus.isEmpty()) {
                item(key = "status_empty") {
                    Text(
                        "No call statuses yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                }
            } else {
                itemsIndexed(withStatus, key = { idx, c -> "status_${idx}_${c.number}" }) { _, custom ->
                    val contact = vm.findContact(custom.number)
                    SettingRow(
                        title = contact?.name ?: custom.number,
                        subtitle = listOf(custom.statusEmoji, custom.statusText)
                            .filter { it.isNotBlank() }.joinToString(" "),
                        iconRes = R.drawable.ic_mood,
                        onClick = { pendingEdit = custom },
                        trailing = {
                            IconButton(onClick = { vm.removeContactStatus(custom.number) }) {
                                Icon(
                                    painterResource(R.drawable.ic_close),
                                    contentDescription = "Remove status",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    if (showPicker) {
        ContactPickerDialog(
            contacts = vm.contacts,
            title = "Choose a contact",
            onPick = { contact ->
                showPicker = false
                pendingNumber = contact.number
            },
            onDismiss = { showPicker = false }
        )
    }
    pendingEdit?.let { custom ->
        EmojiStatusDialog(
            initialEmoji = custom.statusEmoji,
            initialText = custom.statusText,
            onSave = { emoji, text -> vm.setContactStatus(custom.number, emoji, text) },
            onRemove = { vm.removeContactStatus(custom.number) },
            onDismiss = { pendingEdit = null }
        )
    }
    pendingNumber?.let { number ->
        val normalized = PhoneUtils.normalize(number)
        val existing = vm.custom.contacts.firstOrNull { it.number == normalized }
        EmojiStatusDialog(
            initialEmoji = existing?.statusEmoji.orEmpty(),
            initialText = existing?.statusText.orEmpty(),
            onSave = { emoji, text -> vm.setContactStatus(number, emoji, text) },
            onRemove = if (existing != null && existing.hasStatus) {
                { vm.removeContactStatus(number) }
            } else null,
            onDismiss = { pendingNumber = null }
        )
    }
}

// ---- Manage calls --------------------------------------------------------

@Composable
fun ManageCallsScreen(
    vm: DialerViewModel,
    onBack: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenGroups: () -> Unit,
    onOpenBlocked: () -> Unit,
    onOpenAutoRedial: () -> Unit,
    onOpenSpeedDial: () -> Unit,
    onRequestCallScreening: () -> Unit
) {
    val data = vm.custom
    val activeCount = data.profiles.count { it.enabled }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Manage calls", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            SettingRow(
                title = "Profiles",
                subtitle = "${data.profiles.size} profile(s), $activeCount enabled · time and day based backgrounds and reject rules",
                iconRes = R.drawable.ic_schedule,
                onClick = onOpenProfiles
            )
            SettingRow(
                title = "Groups",
                subtitle = "${data.groups.size} group(s) · share a background and ringtone",
                iconRes = R.drawable.ic_groups,
                onClick = onOpenGroups
            )
            SettingRow(
                title = "Blocked numbers",
                subtitle = "${data.blockedNumbers.size} blocked",
                iconRes = R.drawable.ic_block,
                iconTint = MaterialTheme.colorScheme.error,
                onClick = onOpenBlocked
            )
            SettingRow(
                title = "Auto redial",
                subtitle = if (data.settings.autoRedial)
                    "On · every ${data.settings.autoRedialIntervalMs / 1000}s · up to ${data.settings.autoRedialMaxCount} attempts"
                else "Off",
                iconRes = R.drawable.ic_redial,
                onClick = onOpenAutoRedial
            )
            SettingRow(
                title = "Speed dial",
                subtitle = "${vm.speedDial.size} of 8 keys assigned (long-press 2–9 on keypad)",
                iconRes = R.drawable.ic_speed,
                onClick = onOpenSpeedDial
            )
            SettingRow(
                title = "Call screening access",
                subtitle = if (vm.isCallScreeningRole) "Granted · blocked numbers and profile reject rules work automatically"
                else "Not granted · tap to allow OpenDial to reject blocked callers",
                iconRes = R.drawable.ic_shield,
                onClick = onRequestCallScreening
            )
            InfoCard("Profiles, groups and blocked numbers are applied by OpenDial's call screening service on this device. No number is sent anywhere.")
        }
    }
}

// ---- Profiles ------------------------------------------------------------

@Composable
fun ProfilesScreen(vm: DialerViewModel, onBack: () -> Unit, onAdd: () -> Unit, onEdit: (String) -> Unit) {
    var pendingDelete by remember { mutableStateOf<CallProfile?>(null) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(Modifier.fillMaxSize()) {
            TopBar(title = "Profiles", onBack = onBack)
            if (vm.custom.profiles.isEmpty()) {
                EmptyState(
                    iconRes = R.drawable.ic_schedule,
                    title = "No profiles yet",
                    message = "Create a profile for a time window (for example 10 PM – 7 AM) to change the call screen and optionally reject unknown callers.",
                    actionLabel = "Add profile",
                    onAction = onAdd,
                    modifier = Modifier.padding(bottom = 80.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 112.dp)
                ) {
                    items(vm.custom.profiles, key = { it.id }) { profile ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .clickable { onEdit(profile.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        profile.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${PhoneUtils.hourLabel(profile.startHour)} – ${PhoneUtils.hourLabel(profile.endHour)} · ${PhoneUtils.daysSummary(profile.daysMask)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val extras = buildList {
                                        add(profileActionLabel(profile.action))
                                        if (profile.hasBackground) add("bg: ${backgroundSummary(profile.backgroundType, profile.backgroundPath)}")
                                        if (profile.hasRingtone) add("ringtone")
                                    }.joinToString(" · ")
                                    Text(
                                        extras,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (profile.action == "none") MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.primary
                                    )
                                }
                                Switch(
                                    checked = profile.enabled,
                                    onCheckedChange = { checked -> vm.updateProfile(profile.copy(enabled = checked)) }
                                )
                                IconButton(onClick = { onEdit(profile.id) }) {
                                    Icon(
                                        painterResource(R.drawable.ic_edit),
                                        contentDescription = "Edit profile",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { pendingDelete = profile }) {
                                    Icon(
                                        painterResource(R.drawable.ic_delete),
                                        contentDescription = "Delete profile",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onAdd,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = "Add profile")
        }
    }
    pendingDelete?.let { profile ->
        ConfirmDialog(
            title = "Delete profile?",
            message = "Delete \"${profile.name}\"? Its background and ringtone copies will be removed.",
            confirmLabel = "Delete",
            onConfirm = {
                vm.deleteProfile(profile.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
fun ProfileEditorScreen(
    vm: DialerViewModel,
    profileId: String?,
    onBack: () -> Unit,
    onRequestCallScreening: () -> Unit
) {
    val existing = remember(profileId, vm.custom.profiles) {
        profileId?.let { id -> vm.custom.profiles.firstOrNull { it.id == id } }
    }
    var name by remember(profileId) { mutableStateOf(existing?.name ?: "Night") }
    var startHour by remember(profileId) { mutableStateOf(existing?.startHour ?: 22) }
    var endHour by remember(profileId) { mutableStateOf(existing?.endHour ?: 7) }
    var daysMask by remember(profileId) { mutableStateOf(existing?.daysMask ?: 0x7F) }
    var action by remember(profileId) { mutableStateOf(existing?.action ?: "none") }
    var vibrate by remember(profileId) { mutableStateOf(existing?.vibrate ?: true) }
    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(
            title = if (existing == null) "New profile" else "Edit profile",
            onBack = onBack,
            actions = {
                TextButton(
                    onClick = {
                        val safeName = name.trim().ifEmpty { "Profile" }
                        if (existing == null) {
                            vm.addProfile(safeName, startHour, endHour, daysMask, action)
                        } else {
                            vm.updateProfile(
                                existing.copy(
                                    name = safeName,
                                    startHour = startHour,
                                    endHour = endHour,
                                    daysMask = daysMask,
                                    action = action,
                                    vibrate = vibrate
                                )
                            )
                        }
                        onBack()
                    }
                ) { Text("Save", fontWeight = FontWeight.SemiBold) }
            }
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            LivePreviewCard(
                label = "Live preview · ${name.trim().ifEmpty { "Profile" }}",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                ProfileLivePreview(
                    name = name,
                    daysMask = daysMask,
                    startHour = startHour,
                    endHour = endHour,
                    action = action,
                    vibrate = vibrate
                )
            }
            Column(Modifier.padding(horizontal = 16.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Profile name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            SectionTitle("Days")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                days.forEachIndexed { index, label ->
                    val selected = (daysMask shr index) and 1 == 1
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable {
                                daysMask = if (selected) daysMask and (1 shl index).inv() else daysMask or (1 shl index)
                            }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label.take(2),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Text(
                PhoneUtils.daysSummary(daysMask),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, top = 6.dp)
            )
            SectionTitle("Time window")
            HourRow("From", startHour) { startHour = it }
            HourRow("To", endHour) { endHour = it }
            Text(
                if (startHour == endHour) "Start and end are equal, so the profile applies for the whole selected day(s)."
                else if (startHour > endHour) "Overnight window: ${PhoneUtils.hourLabel(startHour)} until ${PhoneUtils.hourLabel(endHour)} next day."
                else "Active from ${PhoneUtils.hourLabel(startHour)} to ${PhoneUtils.hourLabel(endHour)}.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            SectionTitle("When this profile is active")
            listOf(
                "none" to "No rejection",
                "reject_unknown" to "Reject unknown callers",
                "reject_all" to "Reject all calls"
            ).forEach { (value, label) ->
                RadioRow(
                    title = label,
                    subtitle = when (value) {
                        "reject_unknown" -> "Callers not saved in your contacts are rejected"
                        "reject_all" -> "Every incoming call is rejected during this window"
                        else -> "Calls ring normally"
                    },
                    selected = action == value,
                    onClick = { action = value }
                )
            }
            if (action != "none" && !vm.isCallScreeningRole) {
                InfoCard("Automatic rejection needs call screening access on Android 10 and newer.")
                Row(Modifier.padding(horizontal = 16.dp)) {
                    OutlinedButton(onClick = onRequestCallScreening) { Text("Grant call screening access") }
                }
            }
            if (existing != null) {
                SwitchRow(
                    title = "Vibrate",
                    subtitle = "Uses phone's system vibrate setting",
                    iconRes = R.drawable.ic_vibration,
                    checked = vibrate,
                    onCheckedChange = { vibrate = it }
                )
            } else {
                SettingRow(
                    title = "Vibrate",
                    subtitle = "Uses phone's system vibrate setting",
                    iconRes = R.drawable.ic_vibration
                )
            }

            if (existing != null) {
                SectionTitle("Profile customization")
                val current = vm.custom.profiles.firstOrNull { it.id == existing.id } ?: existing
                SettingRow(
                    title = "Call screen background",
                    subtitle = if (current.hasBackground) backgroundSummary(current.backgroundType, current.backgroundPath) else "None (falls back to the next rule)",
                    iconRes = R.drawable.ic_wallpaper,
                    onClick = { pickerTarget = "background" }
                )
                SettingRow(
                    title = "Ringtone",
                    subtitle = current.ringtonePath?.let { "Custom: ${File(it).name}" } ?: "System default",
                    iconRes = R.drawable.ic_music_note,
                    onClick = { pickerTarget = "ringtone" }
                )
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_delete), contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Delete profile", color = MaterialTheme.colorScheme.error)
                }
            } else {
                InfoCard("Save the profile first, then reopen it to add a background, ringtone and advanced options.")
            }
        }
    }

    when (pickerTarget) {
        "background" -> if (existing != null) {
            val current = vm.custom.profiles.firstOrNull { it.id == existing.id } ?: existing
            BackgroundPickerDialog(
                title = "Profile background",
                currentType = current.backgroundType,
                currentPath = current.backgroundPath,
                onPickGradient = { id -> vm.setProfileGradient(existing.id, id) },
                onPickMedia = { uri, type -> vm.setProfileBackground(existing.id, uri, type) },
                onRemove = { vm.removeProfileBackground(existing.id) },
                onDismiss = { pickerTarget = null }
            )
        }
        "ringtone" -> if (existing != null) {
            val current = vm.custom.profiles.firstOrNull { it.id == existing.id } ?: existing
            RingtonePickerDialog(
                title = "Profile ringtone",
                subtitle = "Played for calls that arrive while this profile is active, when the caller has no own ringtone.",
                mime = "audio/*",
                currentPath = current.ringtonePath,
                onPick = { uri -> vm.setProfileRingtone(existing.id, uri) },
                onRemove = { vm.removeProfileRingtone(existing.id) },
                onDismiss = { pickerTarget = null }
            )
        }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Delete profile?",
            message = "Delete \"${existing.name}\"?",
            confirmLabel = "Delete",
            onConfirm = {
                vm.deleteProfile(existing.id)
                confirmDelete = false
                onBack()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun HourRow(label: String, hour: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, modifier = Modifier.width(64.dp))
        OutlinedButton(onClick = { onChange((hour + 23) % 24) }, modifier = Modifier.size(48.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            Text("−", fontSize = 20.sp)
        }
        Text(
            PhoneUtils.hourLabel(hour),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        OutlinedButton(onClick = { onChange((hour + 1) % 24) }, modifier = Modifier.size(48.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            Text("+", fontSize = 20.sp)
        }
    }
}

// ---- Groups --------------------------------------------------------------

@Composable
fun GroupsScreen(vm: DialerViewModel, onBack: () -> Unit, onEditGroup: (String) -> Unit) {
    var showAdd by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CallGroup?>(null) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(Modifier.fillMaxSize()) {
            TopBar(title = "Groups", onBack = onBack)
            if (vm.custom.groups.isEmpty()) {
                EmptyState(
                    iconRes = R.drawable.ic_groups,
                    title = "No groups yet",
                    message = "Create a group like Family or Work to give several contacts the same call-screen background and ringtone.",
                    actionLabel = "Add group",
                    onAction = { showAdd = true },
                    modifier = Modifier.padding(bottom = 80.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 112.dp)
                ) {
                    items(vm.custom.groups, key = { it.id }) { group ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .clickable { onEditGroup(group.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_groups),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(group.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    val bits = buildList {
                                        add("${group.numbers.size} member(s)")
                                        if (group.hasBackground) add("bg: ${backgroundSummary(group.backgroundType, group.backgroundPath)}")
                                        if (group.hasRingtone) add("ringtone")
                                    }.joinToString(" · ")
                                    Text(bits, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onEditGroup(group.id) }) {
                                    Icon(painterResource(R.drawable.ic_edit), contentDescription = "Edit group", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { pendingDelete = group }) {
                                    Icon(painterResource(R.drawable.ic_delete), contentDescription = "Delete group", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = "Add group")
        }
    }
    if (showAdd) {
        TextEntryDialog(
            title = "New group",
            label = "Group name",
            confirmLabel = "Create",
            onConfirm = { name ->
                vm.addGroup(name, emptyList())
                showAdd = false
            },
            onDismiss = { showAdd = false }
        )
    }
    pendingDelete?.let { group ->
        ConfirmDialog(
            title = "Delete group?",
            message = "Delete \"${group.name}\"? Contacts stay in your address book.",
            confirmLabel = "Delete",
            onConfirm = {
                vm.deleteGroup(group.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
fun GroupEditorScreen(vm: DialerViewModel, groupId: String, onBack: () -> Unit) {
    val group = vm.custom.groups.firstOrNull { it.id == groupId }
    LaunchedEffect(group == null) {
        if (group == null) onBack()
    }
    if (group == null) return
    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var showContactPicker by remember { mutableStateOf(false) }
    var showAddNumber by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(
            title = group.name,
            onBack = onBack,
            actions = {
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(painterResource(R.drawable.ic_delete), contentDescription = "Delete group", tint = MaterialTheme.colorScheme.error)
                }
            }
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp)
        ) {
            item(key = "group_header") {
                LivePreviewCard(
                    label = "Live preview · ${group.name}",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    GroupLivePreview(
                        name = group.name,
                        members = group.numbers.map { number ->
                            val contact = vm.findContact(number)
                            (contact?.name ?: number) to (contact?.number ?: number)
                        },
                        backgroundLabel = if (group.hasBackground) backgroundSummary(group.backgroundType, group.backgroundPath) else "None",
                        ringtoneLabel = if (group.hasRingtone) "Custom" else "System default"
                    )
                }
                SectionTitle("Group customization")
                SettingRow(
                    title = "Call screen background",
                    subtitle = if (group.hasBackground) backgroundSummary(group.backgroundType, group.backgroundPath) else "None",
                    iconRes = R.drawable.ic_wallpaper,
                    onClick = { pickerTarget = "background" }
                )
                SettingRow(
                    title = "Ringtone",
                    subtitle = group.ringtonePath?.let { "Custom: ${File(it).name}" } ?: "System default",
                    iconRes = R.drawable.ic_music_note,
                    onClick = { pickerTarget = "ringtone" }
                )
                SectionTitle("Members (${group.numbers.size})")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = { showContactPicker = true }, modifier = Modifier.weight(1f)) {
                        Icon(painterResource(R.drawable.ic_groups), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add contacts")
                    }
                    OutlinedButton(onClick = { showAddNumber = true }, modifier = Modifier.weight(1f)) {
                        Text("Add number")
                    }
                }
            }
            if (group.numbers.isEmpty()) {
                item(key = "group_empty") {
                    Text(
                        "No members yet. Add contacts or type a number.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
            } else {
                itemsIndexed(group.numbers, key = { idx, num -> "member_${idx}_$num" }) { _, number ->
                    val contact = vm.findContact(number)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContactAvatar(contact?.name, contact?.number ?: number, contact?.contactId ?: -1L, 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(contact?.name ?: number, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1)
                            if (contact != null) {
                                Text(contact.number, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = {
                            vm.updateGroup(group.copy(numbers = group.numbers.filterNot { it == number }))
                        }) {
                            Icon(painterResource(R.drawable.ic_close), contentDescription = "Remove member", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item(key = "group_info") {
                InfoCard("Contacts in a group don't need to be assigned one by one. A contact can belong to one group; contact-specific settings win over group settings.")
            }
        }
    }

    when (pickerTarget) {
        "background" -> BackgroundPickerDialog(
            title = "Group background",
            currentType = group.backgroundType,
            currentPath = group.backgroundPath,
            onPickGradient = { id -> vm.setGroupGradient(groupId, id) },
            onPickMedia = { uri, type -> vm.setGroupBackground(groupId, uri, type) },
            onRemove = { vm.removeGroupBackground(groupId) },
            onDismiss = { pickerTarget = null }
        )
        "ringtone" -> RingtonePickerDialog(
            title = "Group ringtone",
            subtitle = "Played when a member of this group calls without a contact-specific ringtone.",
            mime = "audio/*",
            currentPath = group.ringtonePath,
            onPick = { uri -> vm.setGroupRingtone(groupId, uri) },
            onRemove = { vm.removeGroupRingtone(groupId) },
            onDismiss = { pickerTarget = null }
        )
    }

    if (showContactPicker) {
        MultiContactPickerDialog(
            contacts = vm.contacts,
            title = "Add members",
            initiallySelected = group.numbers.toSet(),
            confirmLabel = "Update",
            onConfirm = { selected ->
                val knownNormalized = vm.contacts.map { it.normalized }.toSet()
                val picked = selected.map { it.normalized }.distinct()
                val merged = (group.numbers.filterNot { it in knownNormalized } + picked).distinct()
                vm.updateGroup(group.copy(numbers = merged))
                showContactPicker = false
            },
            onDismiss = { showContactPicker = false }
        )
    }
    if (showAddNumber) {
        TextEntryDialog(
            title = "Add number",
            label = "Phone number",
            confirmLabel = "Add",
            onConfirm = { raw ->
                val key = PhoneUtils.normalize(raw).ifEmpty { raw.trim() }
                if (key.isNotBlank() && key !in group.numbers) {
                    vm.updateGroup(group.copy(numbers = group.numbers + key))
                }
                showAddNumber = false
            },
            onDismiss = { showAddNumber = false }
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete group?",
            message = "Delete \"${group.name}\"? Contacts stay in your address book.",
            confirmLabel = "Delete",
            onConfirm = {
                vm.deleteGroup(groupId)
                confirmDelete = false
                onBack()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

// ---- Blocked numbers -----------------------------------------------------

@Composable
fun BlockedNumbersScreen(vm: DialerViewModel, onBack: () -> Unit, onRequestCallScreening: () -> Unit) {
    var showAdd by remember { mutableStateOf(false) }
    var showAddPrefix by remember { mutableStateOf(false) }
    var showPick by remember { mutableStateOf(false) }
    val settings = vm.custom.settings
    val prefixes = vm.custom.blockedPrefixes
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Spam Shield & Blocked", onBack = onBack)
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp)
        ) {
            item(key = "blocked_header") {
                if (!vm.isCallScreeningRole) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                "Allow call screening access",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "OpenDial needs the call screening role on Android 10+ to reject blocked numbers and spam prefixes automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = onRequestCallScreening) { Text("Grant access") }
                        }
                    }
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Text(
                            "Offline Spam Shield",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                        SwitchRow(
                            title = "Block private / hidden numbers",
                            subtitle = "Silently reject calls with no caller ID",
                            checked = settings.blockPrivateNumbers,
                            onCheckedChange = { vm.setBlockPrivateNumbers(it) }
                        )
                        SwitchRow(
                            title = "VIP favourites bypass",
                            subtitle = "Always let starred favourites through prefix & profile rules",
                            checked = settings.vipBypassSpamShield,
                            onCheckedChange = { vm.setVipBypassSpamShield(it) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Prefix rules (wildcards)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showAddPrefix = true }) { Text("+ Add prefix") }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.danish.opendial.util.SpamShield.PRESET_RULES.forEach { (rule, label) ->
                        val active = rule in prefixes
                        androidx.compose.material3.FilterChip(
                            selected = active,
                            onClick = {
                                if (active) vm.removeBlockedPrefix(rule) else vm.addBlockedPrefix(rule)
                            },
                            label = {
                                Text(
                                    rule,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        )
                    }
                }
            }
            if (prefixes.isNotEmpty()) {
                itemsIndexed(prefixes, key = { idx, rule -> "prefix_${idx}_$rule" }) { _, rule ->
                    SettingRow(
                        title = rule,
                        subtitle = "Blocks numbers starting with ${rule.trimEnd('*')}",
                        iconRes = R.drawable.ic_shield,
                        iconTint = MaterialTheme.colorScheme.error,
                        onClick = null,
                        trailing = {
                            TextButton(onClick = { vm.removeBlockedPrefix(rule) }) { Text("Remove") }
                        }
                    )
                }
            } else {
                item(key = "prefixes_empty") {
                    Text(
                        "Tap 140*, 1600*, or 1800* above to block common telemarketers offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
            }
            item(key = "blocked_actions") {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = { showAdd = true }, modifier = Modifier.weight(1f)) {
                        Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add number")
                    }
                    OutlinedButton(onClick = { showPick = true }, modifier = Modifier.weight(1f)) {
                        Icon(painterResource(R.drawable.ic_contacts), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("From contacts")
                    }
                }
            }
            if (vm.custom.blockedNumbers.isEmpty()) {
                item(key = "blocked_empty") {
                    Text(
                        "No blocked numbers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                }
            } else {
                itemsIndexed(vm.custom.blockedNumbers, key = { idx, number -> "blocked_${idx}_$number" }) { _, number ->
                    val contact = vm.findContact(number)
                    SettingRow(
                        title = contact?.name ?: number,
                        subtitle = if (contact != null) number else "Blocked number",
                        iconRes = R.drawable.ic_block,
                        iconTint = MaterialTheme.colorScheme.error,
                        onClick = null,
                        trailing = {
                            TextButton(onClick = { vm.setBlocked(number, false) }) { Text("Unblock") }
                        }
                    )
                }
            }
            item(key = "blocked_info") {
                InfoCard("Blocked callers, prefix rules, and private numbers are rejected silently by OpenDial's call screening service. Everything runs 100% locally with zero internet access.")
            }
        }
    }
    if (showAdd) {
        TextEntryDialog(
            title = "Block a number",
            label = "Phone number",
            confirmLabel = "Block",
            onConfirm = { raw ->
                if (raw.isNotBlank()) vm.setBlocked(raw, true)
                showAdd = false
            },
            onDismiss = { showAdd = false }
        )
    }
    if (showAddPrefix) {
        TextEntryDialog(
            title = "Block a prefix rule",
            label = "Prefix (e.g. 140 or +91140*)",
            confirmLabel = "Add rule",
            onConfirm = { raw ->
                if (raw.isNotBlank()) vm.addBlockedPrefix(raw)
                showAddPrefix = false
            },
            onDismiss = { showAddPrefix = false }
        )
    }
    if (showPick) {
        ContactPickerDialog(
            contacts = vm.contacts,
            title = "Block a contact",
            onPick = { contact ->
                vm.setBlocked(contact.number, true)
                showPick = false
            },
            onDismiss = { showPick = false }
        )
    }
}

// ---- Auto redial ---------------------------------------------------------

@Composable
fun AutoRedialScreen(vm: DialerViewModel, onBack: () -> Unit) {
    val settings = vm.custom.settings
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Auto redial", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            LivePreviewCard(
                label = "Live preview · notification",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                AutoRedialLivePreview(
                    enabled = settings.autoRedial,
                    intervalMs = settings.autoRedialIntervalMs,
                    maxCount = settings.autoRedialMaxCount
                )
            }
            SwitchRow(
                title = "Auto redial",
                subtitle = "Redial automatically when an outgoing call ends busy or fails before connecting",
                iconRes = R.drawable.ic_redial,
                checked = settings.autoRedial,
                onCheckedChange = { checked -> vm.updateSettings { it.copy(autoRedial = checked) } }
            )
            SectionTitle("Redial interval")
            listOf(1000 to "1 second", 2000 to "2 seconds", 5000 to "5 seconds").forEach { (ms, label) ->
                RadioRow(
                    title = label,
                    selected = settings.autoRedialIntervalMs == ms,
                    onClick = { vm.updateSettings { it.copy(autoRedialIntervalMs = ms) } }
                )
            }
            SectionTitle("Maximum attempts")
            listOf(1, 2, 3, 5).forEach { count ->
                RadioRow(
                    title = "$count attempt" + if (count > 1) "s" else "",
                    selected = settings.autoRedialMaxCount == count,
                    onClick = { vm.updateSettings { it.copy(autoRedialMaxCount = count) } }
                )
            }
            InfoCard("Only outgoing calls that never connected because of busy, network error or remote failure are redialed. A notification shows the countdown with a Cancel button. Redial stops when a call connects or you start another call.")
        }
    }
}

// ---- Speed dial ----------------------------------------------------------

@Composable
fun SpeedDialScreen(vm: DialerViewModel, onBack: () -> Unit) {
    var pickForKey by remember { mutableStateOf<Int?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Speed dial", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            LivePreviewCard(
                label = "Live preview · long-press a key 2–9 to call",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                SpeedDialLivePreview(speedDial = vm.speedDial, highlightKey = pickForKey)
            }
            InfoCard("Long-press a key 2–9 on the keypad to call its speed-dial contact. Speed-dial contacts are also added to Favourites. Long-press 1 calls voicemail.")
            (2..9).forEach { key ->
                val fav = vm.speedDial[key]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { pickForKey = key }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            key.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            fav?.name ?: "Not set",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            if (fav != null) "Speed dial $key · ${fav.number}" else "Tap to assign a contact",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (fav != null) {
                        IconButton(onClick = { vm.clearSpeedDial(key) }) {
                            Icon(painterResource(R.drawable.ic_close), contentDescription = "Clear speed dial $key", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
    pickForKey?.let { key ->
        ContactPickerDialog(
            contacts = vm.contacts,
            title = "Speed dial $key",
            onPick = { contact ->
                vm.setSpeedDial(key, contact.number, contact.name)
                pickForKey = null
            },
            onDismiss = { pickForKey = null }
        )
    }
}

// ---- After call options --------------------------------------------------

@Composable
fun AfterCallSettingsScreen(vm: DialerViewModel, onBack: () -> Unit) {
    val settings = vm.custom.settings
    val context = LocalContext.current
    var showVoicemailDialog by remember { mutableStateOf(false) }
    val systemVoicemail = remember {
        try {
            @Suppress("DEPRECATION")
            context.getSystemService(android.telephony.TelephonyManager::class.java)?.voiceMailNumber
        } catch (_: Exception) {
            null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "After Call Options", onBack = onBack)
        val effectiveVoicemail = settings.voicemailNumber.ifBlank { systemVoicemail.orEmpty() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            LivePreviewCard(
                label = "Live preview · after-call behaviour & voicemail",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                AfterCallLivePreview(voicemail = effectiveVoicemail, summaryEnabled = settings.callEndedSummary)
            }
            SectionTitle("After a call")
            InfoCard(
                if (settings.callEndedSummary) {
                    "Call-ended summary is ON: when a call ends, a small card shows the duration and recording status with Call back · Add note · Save number · Done. Tap Done (or Back) to return to Home."
                } else {
                    "The call screen closes automatically as soon as a call ends — you go straight back to Home. No after-call summary screen is left open."
                }
            )
            SwitchRow(
                title = "Call-ended summary",
                subtitle = "Show duration, recording status and quick actions after a call ends (off by default)",
                iconRes = R.drawable.ic_history,
                checked = settings.callEndedSummary,
                onCheckedChange = { checked -> vm.updateSettings { it.copy(callEndedSummary = checked) } }
            )
            SectionTitle("Voicemail")
            SettingRow(
                title = "Voicemail number",
                subtitle = settings.voicemailNumber.ifBlank {
                    systemVoicemail?.takeIf { it.isNotBlank() }?.let { "System: $it" } ?: "Not set"
                },
                iconRes = R.drawable.ic_voicemail,
                onClick = { showVoicemailDialog = true },
                trailing = {
                    TextButton(onClick = {
                        val target = settings.voicemailNumber.ifBlank { systemVoicemail.orEmpty() }
                        if (target.isBlank()) {
                            android.widget.Toast.makeText(context, "Set a voicemail number first", android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            PhoneUtils.call(context, target)
                        }
                    }) { Text("Call") }
                }
            )
            InfoCard("Long-press 1 on the keypad calls your voicemail number. The number is stored locally and can be exported in your backup.")
        }
    }
    if (showVoicemailDialog) {
        TextEntryDialog(
            title = "Voicemail number",
            label = "Phone number",
            initialValue = settings.voicemailNumber,
            confirmLabel = "Save",
            onConfirm = { value ->
                vm.updateSettings { it.copy(voicemailNumber = value.trim()) }
                showVoicemailDialog = false
            },
            onDismiss = { showVoicemailDialog = false }
        )
    }
}
