package com.danish.opendial.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.danish.opendial.BuildConfigInfo
import com.danish.opendial.DialerViewModel
import com.danish.opendial.LocalRequirePrivateAccess
import com.danish.opendial.R
import com.danish.opendial.data.RecentlyDeletedRepository
import com.danish.opendial.ui.components.ConfirmDialog
import com.danish.opendial.ui.components.EmptyState
import com.danish.opendial.ui.components.RadioRow
import com.danish.opendial.ui.components.SettingRow
import com.danish.opendial.ui.components.SwitchRow
import com.danish.opendial.ui.components.TopBar
import com.danish.opendial.util.AppIcons
import com.danish.opendial.util.SettingsSearch
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.UiStyleConfig
import com.danish.opendial.ui.theme.AccentPalettes
import com.danish.opendial.ui.theme.LocalAccentColor
import com.danish.opendial.ui.theme.accentLabel
import com.danish.opendial.ui.theme.normalizeAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun SettingsSection(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = LocalAccentColor.current,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsPickerDialog(
    title: String,
    options: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (label, action) ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                action()
                                onDismiss()
                            }
                            .padding(vertical = 12.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun QuickResponsesEditorDialog(
    initial: List<String>,
    onSave: (List<String>) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var items by remember { mutableStateOf(initial) }
    var draft by remember { mutableStateOf("") }
    var confirmReset by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick responses") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    "Templates shown when you decline an incoming call with a message. Stored locally only.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                items.forEachIndexed { index, msg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = { items = items.filterIndexed { i, _ -> i != index } },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = "Remove template",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (items.size < 10) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { if (it.length <= 120) draft = it },
                            placeholder = { Text("Add a reply...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        TextButton(
                            enabled = draft.trim().isNotEmpty(),
                            onClick = {
                                val cleaned = draft.trim()
                                if (cleaned.isNotEmpty() && cleaned !in items) {
                                    items = items + cleaned
                                }
                                draft = ""
                            }
                        ) { Text("Add") }
                    }
                }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = { confirmReset = true }) { Text("Reset defaults") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val pending = draft.trim()
                    val finalList = if (pending.isNotEmpty() && pending !in items && items.size < 10) {
                        items + pending
                    } else {
                        items
                    }
                    onSave(finalList)
                }
            ) { Text("Save") }
        }
    )
    if (confirmReset) {
        ConfirmDialog(
            title = "Reset quick responses?",
            message = "Replace your custom quick-reject templates with the default replies?",
            confirmLabel = "Reset",
            onConfirm = {
                confirmReset = false
                onReset()
            },
            onDismiss = { confirmReset = false }
        )
    }
}

private data class SettingsEntry(
    val title: String,
    val subtitle: String?,
    val section: String,
    val keywords: String = "",
    val searchOnly: Boolean = false,
    val content: @Composable () -> Unit
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SettingsSearchField(query: String, onQueryChange: (String) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 8.dp),
        placeholder = {
            Text(
                text = "Search settings",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(50),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() })
    )
}

@Composable
fun SettingsScreen(
    vm: DialerViewModel,
    onBack: () -> Unit,
    onOpenAppIcons: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenDialPadSettings: (String?) -> Unit,
    onOpenAnswerGesture: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenRecentlyDeleted: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenPersonalize: () -> Unit,
    onOpenManageCalls: () -> Unit,
    onOpenAfterCall: () -> Unit,
    onOpenAutoRedial: () -> Unit,
    onOpenBlocked: () -> Unit,
    onOpenSpeedDial: () -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestCallScreening: () -> Unit
) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val requirePrivateAccess = LocalRequirePrivateAccess.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var confirmReset by remember { mutableStateOf(false) }
    var themeDialog by remember { mutableStateOf(false) }
    var blurDialog by remember { mutableStateOf(false) }
    var callLimitDialog by remember { mutableStateOf(false) }
    var incomingDialog by remember { mutableStateOf(false) }
    var languageDialog by remember { mutableStateOf(false) }
    var tabsDialog by remember { mutableStateOf(false) }
    var quickResponsesDialog by remember { mutableStateOf(false) }
    var bubbleDialog by remember { mutableStateOf(false) }
    var simDialog by remember { mutableStateOf(false) }
    var miscDialog by remember { mutableStateOf(false) }
    var infoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    val missing = vm.missingCorePermissions

    fun launchSystem(intent: Intent, failMessage: String) {
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, failMessage, Toast.LENGTH_LONG).show()
        }
    }

    val dp = vm.custom.settings
    val blurLabel = when (dp.blurRadius) {
        0 -> "Turned off"
        in 1..4 -> "Low"
        in 5..11 -> "Medium"
        else -> "High"
    }
    val themeLabel = when (vm.themeMode) {
        "dark" -> "Dark"
        "light" -> "Light"
        else -> "System default"
    }
    val dialPadSummary = "${dialPadLookLabel(dp.dialPadLook)} · ${dialPadFontLabel(dp.dialPadFont)} font · " +
        "${dp.dialPadKeySize} dp keys · ${dp.dialPadVerticalPosition}% position"
    val dialPadKeywords = "dialpad dial pad popup keypad keys numbers tones sound vibration haptic letters digit font " +
        "size spacing padding background colour color shape style corner roundness dock classic classic look " +
        "vertical position top bottom drag resize number card suggestion operator sim pixel material " +
        "tonal borderless glass outline mini compact normal large xl preset inter"

    // Every setting is one searchable entry; extra search-only rows deep-link into the
    // Dial pad screen so individual dial pad controls are findable from Settings search.
    val entries = mutableListOf<SettingsEntry>()

    // ---------------- Appearance ----------------
    entries.add(SettingsEntry(
        title = "App icon",
        subtitle = "Customize icon which appears on your home screen",
        section = "Appearance",
        keywords = "icon launcher logo home screen app",
        content = {
            SettingRow(
                title = "App icon",
                subtitle = "Customize icon which appears on your home screen",
                iconRes = R.drawable.category_fill,
                onClick = onOpenAppIcons
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Color",
        subtitle = "${accentLabel(vm.uiPrefs.accentColor)} · theme, black mode and accent colour",
        section = "Appearance",
        keywords = "colour color accent palette theme black mode dark light appearance",
        content = {
            SettingRow(
                title = "Color",
                subtitle = "${accentLabel(vm.uiPrefs.accentColor)} · theme, black mode and accent colour",
                iconRes = R.drawable.palette_fill_w200,
                iconTint = MaterialTheme.colorScheme.primary,
                onClick = onOpenAppearance
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Tabs",
        subtitle = "Change visible tabs, order and default tab",
        section = "Appearance",
        keywords = "tabs bottom navigation notes favourites recents contacts order",
        content = {
            SettingRow(
                title = "Tabs",
                subtitle = "Change visible tabs, order and default tab",
                iconRes = R.drawable.shelf_auto_hide,
                onClick = { tabsDialog = true }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Contact avatar",
        subtitle = "Contact photos come from your phone contacts",
        section = "Appearance",
        keywords = "contact avatar photo picture image",
        content = {
            SettingRow(
                title = "Contact avatar",
                subtitle = "Contact photos come from your phone contacts",
                iconRes = R.drawable.account_circle_fill,
                onClick = {
                    infoDialog = "Contact avatar" to "OpenDial reads contact photos from this phone. Sharing an avatar with other phones needs an online service, which OpenDial does not use."
                }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Theme",
        subtitle = themeLabel,
        section = "Appearance",
        keywords = "theme dark light system mode appearance",
        content = {
            SettingRow(
                title = "Theme",
                subtitle = themeLabel,
                iconRes = R.drawable.dark_mode_fill,
                onClick = { themeDialog = true }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Call screen blur",
        subtitle = blurLabel,
        section = "Appearance",
        keywords = "call screen blur background blurry appearance",
        content = {
            SettingRow(
                title = "Call screen blur",
                subtitle = blurLabel,
                iconRes = R.drawable.blur_on_fill,
                onClick = { blurDialog = true }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Black theme",
        subtitle = "Use a pure black dark theme in dark mode",
        section = "Appearance",
        keywords = "black theme dark amoled pure black background",
        content = {
            SwitchRow(
                title = "Black theme",
                subtitle = "Use a pure black dark theme in dark mode",
                checked = vm.uiPrefs.blackTheme,
                onCheckedChange = { value -> vm.updateUiPrefs { it.copy(blackTheme = value) } }
            )
        }
    ))

    // ---------------- Dial pad (all controls live inside the Dial pad screen) ----------------
    entries.add(SettingsEntry(
        title = "Dial pad",
        subtitle = dialPadSummary,
        section = "Dial pad",
        keywords = dialPadKeywords,
        content = {
            SettingRow(
                title = "Dial pad",
                subtitle = dialPadSummary,
                iconRes = R.drawable.dialpad_fill_pref,
                showChevron = true,
                onClick = { onOpenDialPadSettings(null) }
            )
        }
    ))

    // Search-only deep links into Dial pad sections (visible while typing a query).
    entries.add(SettingsEntry(
        title = "Dial pad look",
        subtitle = "Dock (compact Material popup) or Classic",
        section = "Dial pad",
        keywords = "dial pad look design format template style layout dock classic key shape key style corner roundness panel",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Dial pad look",
                subtitle = "Dock (compact Material popup) or Classic",
                iconRes = R.drawable.dialpad_fill_pref,
                onClick = { onOpenDialPadSettings("look") }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Dial pad background",
        subtitle = "Default, White, Sky, Azure, Mint, Lavender, Warm, Accent, Midnight",
        section = "Dial pad",
        keywords = "dial pad background colour color theme gradient wallpaper preset dark light white midnight sky mint lavender warm accent",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Dial pad background",
                subtitle = "Default, White, Sky, Azure, Mint, Lavender, Warm, Accent, Midnight",
                iconRes = R.drawable.palette_fill_w200,
                onClick = { onOpenDialPadSettings("background") }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Dial pad key size",
        subtitle = "${dp.dialPadKeySize} dp · Mini, Compact, Normal, Large, XL presets",
        section = "Dial pad",
        keywords = "dial pad key size keys big small mini compact normal large xl presets size",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Dial pad key size",
                subtitle = "${dp.dialPadKeySize} dp · Mini, Compact, Normal, Large, XL presets",
                iconRes = R.drawable.dialpad_fill_pref,
                onClick = { onOpenDialPadSettings("size") }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Dial pad digit size",
        subtitle = "${dp.dialPadDigitSize} sp",
        section = "Dial pad",
        keywords = "dial pad digit size number text big small digits size",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Dial pad digit size",
                subtitle = "${dp.dialPadDigitSize} sp",
                iconRes = R.drawable.dialpad_fill_pref,
                onClick = { onOpenDialPadSettings("size") }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Dial pad letters size",
        subtitle = "${dp.dialPadLetterSize} sp",
        section = "Dial pad",
        keywords = "dial pad letters size abc text under digits size",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Dial pad letters size",
                subtitle = "${dp.dialPadLetterSize} sp",
                iconRes = R.drawable.language_fill,
                onClick = { onOpenDialPadSettings("size") }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Dial pad spacing",
        subtitle = "Row ${dp.dialPadGap} dp · column ${dp.dialPadColumnGap} dp",
        section = "Dial pad",
        keywords = "dial pad key spacing gap row column space between keys",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Dial pad spacing",
                subtitle = "Row ${dp.dialPadGap} dp · column ${dp.dialPadColumnGap} dp",
                iconRes = R.drawable.dialpad_fill_pref,
                onClick = { onOpenDialPadSettings("spacing") }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Dial pad padding",
        subtitle = "Sides ${dp.dialPadSidePadding} dp · top ${dp.dialPadTopPadding} dp · bottom ${dp.dialPadBottomPadding} dp",
        section = "Dial pad",
        keywords = "dial pad padding margin left right top bottom edges keypad",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Dial pad padding",
                subtitle = "Sides ${dp.dialPadSidePadding} dp · top ${dp.dialPadTopPadding} dp · bottom ${dp.dialPadBottomPadding} dp",
                iconRes = R.drawable.dialpad_fill_pref,
                onClick = { onOpenDialPadSettings("padding") }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Dial pad vertical position",
        subtitle = "${dp.dialPadVerticalPosition}% · Top to bottom · fixed popup position",
        section = "Dial pad",
        keywords = "dial pad popup vertical position move up down top upper center lower bottom place screen",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Dial pad vertical position",
                subtitle = "${dp.dialPadVerticalPosition}% · Top to bottom · fixed popup position",
                iconRes = R.drawable.swipe_fill,
                onClick = { onOpenDialPadSettings("position") }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Dial pad digit font",
        subtitle = "${dialPadFontLabel(dp.dialPadFont)} · Inter, Regular, Bold, Mono, Serif, Sans, Pixel",
        section = "Dial pad",
        keywords = "dial pad digit font typeface text numbers pixel retro mono serif sans bold regular",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Dial pad digit font",
                subtitle = "${dialPadFontLabel(dp.dialPadFont)} · Inter, Regular, Bold, Mono, Serif, Sans, Pixel",
                iconRes = R.drawable.language_fill,
                onClick = { onOpenDialPadSettings("font") }
            )
        }
    ))
        entries.add(SettingsEntry(
            title = "Dial pad key shape",
            subtitle = "${dialPadShapeLabel(dp.dialPadShape)} · Dock & Classic",
            section = "Dial pad",
            keywords = "dial pad key shape circle rounded square corners classic dock material",
            searchOnly = true,
            content = {
                SettingRow(
                    title = "Dial pad key shape",
                    subtitle = "${dialPadShapeLabel(dp.dialPadShape)} · Dock & Classic",
                    iconRes = R.drawable.dialpad_fill_pref,
                    onClick = { onOpenDialPadSettings("shape") }
                )
            }
        ))
        entries.add(SettingsEntry(
            title = "Dial pad key style",
            subtitle = "Borderless, Tonal, Elevated, Outline, Glass · Dock & Classic",
            section = "Dial pad",
            keywords = "dial pad key style borderless tonal elevated outline glass classic dock material flat",
            searchOnly = true,
            content = {
                SettingRow(
                    title = "Dial pad key style",
                    subtitle = "Borderless, Tonal, Elevated, Outline, Glass · Dock & Classic",
                    iconRes = R.drawable.ic_style,
                    onClick = { onOpenDialPadSettings("style") }
                )
            }
        ))
        entries.add(SettingsEntry(
            title = "Dial pad corner roundness",
            subtitle = "${dp.dialPadCorner}% · Dock & Classic",
            section = "Dial pad",
            keywords = "dial pad corner roundness rounded corners classic dock material",
            searchOnly = true,
            content = {
                SettingRow(
                    title = "Dial pad corner roundness",
                    subtitle = "${dp.dialPadCorner}% · Dock & Classic",
                    iconRes = R.drawable.ic_style,
                    onClick = { onOpenDialPadSettings("shape") }
                )
            }
        ))
    entries.add(SettingsEntry(
        title = "Show dial pad letters (ABC)",
        subtitle = if (dp.dialPadShowLetters) "On" else "Off",
        section = "Dial pad",
        keywords = "dial pad show letters abc under digits switch",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Show dial pad letters (ABC)",
                subtitle = if (dp.dialPadShowLetters) "On" else "Off",
                iconRes = R.drawable.language_fill,
                onClick = { onOpenDialPadSettings("feedback") }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Dial pad key press vibration",
        subtitle = if (dp.dialPadHaptic) "On" else "Off",
        section = "Dial pad",
        keywords = "dial pad key press vibration haptic feedback vibrate buzz switch",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Dial pad key press vibration",
                subtitle = if (dp.dialPadHaptic) "On" else "Off",
                iconRes = R.drawable.vibration_fill,
                onClick = { onOpenDialPadSettings("feedback") }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Dial pad tone",
        subtitle = if (vm.uiPrefs.dialPadTone) "On · DTMF tones while dialling" else "Off",
        section = "Dial pad",
        keywords = "dial pad tone sound dtmf beep keypad audio switch",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Dial pad tone",
                subtitle = if (vm.uiPrefs.dialPadTone) "On · DTMF tones while dialling" else "Off",
                iconRes = R.drawable.dialpad_fill_pref,
                onClick = { onOpenDialPadSettings("feedback") }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Dial pad operator/SIM name",
        subtitle = if (vm.uiPrefs.showOperator) "On" else "Off",
        section = "Dial pad",
        keywords = "dial pad operator sim name carrier network show switch",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Dial pad operator/SIM name",
                subtitle = if (vm.uiPrefs.showOperator) "On" else "Off",
                iconRes = R.drawable.info_fill,
                onClick = { onOpenDialPadSettings("feedback") }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Show dial pad number row",
        subtitle = if (dp.dialPadShowNumberCard) "On · number, copy and backspace above the keys" else "Off",
        section = "Dial pad",
        keywords = "dial pad show number card row copy backspace delete above keys switch",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Show dial pad number row",
                subtitle = if (dp.dialPadShowNumberCard) "On · number, copy and backspace above the keys" else "Off",
                iconRes = R.drawable.ic_style,
                onClick = { onOpenDialPadSettings("feedback") }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Show dial pad suggestion row",
        subtitle = if (dp.dialPadShowSuggestion) "On · contact suggestion and add to contacts" else "Off",
        section = "Dial pad",
        keywords = "dial pad show suggestion row contact add offline hint switch",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Show dial pad suggestion row",
                subtitle = if (dp.dialPadShowSuggestion) "On · contact suggestion and add to contacts" else "Off",
                iconRes = R.drawable.ic_shield,
                onClick = { onOpenDialPadSettings("feedback") }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Reset dial pad to defaults",
        subtitle = "Restore every dial pad setting",
        section = "Dial pad",
        keywords = "dial pad reset restore default defaults clear",
        searchOnly = true,
        content = {
            SettingRow(
                title = "Reset dial pad to defaults",
                subtitle = "Restore every dial pad setting",
                iconRes = R.drawable.autorenew_fill,
                onClick = { onOpenDialPadSettings("reset") }
            )
        }
    ))

    // ---------------- OpenDial Configuration ----------------
    entries.add(SettingsEntry(
        title = "App language",
        subtitle = "English",
        section = "OpenDial Configuration",
        keywords = "language english locale app",
        content = {
            SettingRow(
                title = "App language",
                subtitle = "English",
                iconRes = R.drawable.language_fill,
                onClick = { languageDialog = true }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Backup",
        subtitle = "Backup all your configurations and settings",
        section = "OpenDial Configuration",
        keywords = "backup restore export import file settings data",
        content = {
            SettingRow(
                title = "Backup",
                subtitle = "Backup all your configurations and settings",
                iconRes = R.drawable.backup_fill,
                onClick = onOpenBackup
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Display Incoming Call As",
        subtitle = if (dp.callScreenEnabled) "Full screen" else "Notification",
        section = "OpenDial Configuration",
        keywords = "incoming call full screen notification display",
        content = {
            SettingRow(
                title = "Display Incoming Call As",
                subtitle = if (dp.callScreenEnabled) "Full screen" else "Notification",
                iconRes = R.drawable.phone_callback_fill,
                onClick = { incomingDialog = true }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Full screen calls",
        subtitle = "Show incoming calls in full screen",
        section = "OpenDial Configuration",
        keywords = "full screen calls incoming call screen switch",
        content = {
            SwitchRow(
                title = "Full screen calls",
                subtitle = "Show incoming calls in full screen",
                iconRes = R.drawable.fullscreen_fill,
                checked = dp.callScreenEnabled,
                onCheckedChange = { value ->
                    vm.updateSettings { it.copy(callScreenEnabled = value) }
                }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Auto redial",
        subtitle = if (dp.autoRedial)
            "Every ${dp.autoRedialIntervalMs / 1000}s · up to ${dp.autoRedialMaxCount} times"
        else "Off",
        section = "OpenDial Configuration",
        keywords = "auto redial retry redial interval count call",
        content = {
            SettingRow(
                title = "Auto redial",
                subtitle = if (dp.autoRedial)
                    "Every ${dp.autoRedialIntervalMs / 1000}s · up to ${dp.autoRedialMaxCount} times"
                else "Off",
                iconRes = R.drawable.autorenew_fill,
                onClick = onOpenAutoRedial
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Swipe to call or delete",
        subtitle = "Swipe right to call and left to delete in call history",
        section = "OpenDial Configuration",
        keywords = "swipe call delete remove recents call history gesture switch",
        content = {
            SwitchRow(
                title = "Swipe to call or delete",
                subtitle = "Swipe right to call and left to delete in call history",
                iconRes = R.drawable.swipe_fill,
                checked = vm.uiPrefs.swipeToCall,
                onCheckedChange = { value -> vm.updateUiPrefs { it.copy(swipeToCall = value) } }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Flash alerts",
        subtitle = "Flash the screen when you get an incoming call",
        section = "OpenDial Configuration",
        keywords = "flash alerts blink screen incoming call switch",
        content = {
            SwitchRow(
                title = "Flash alerts",
                subtitle = "Flash the screen when you get an incoming call",
                iconRes = R.drawable.flash_on_fill,
                checked = vm.uiPrefs.flashAlerts,
                onCheckedChange = { value -> vm.updateUiPrefs { it.copy(flashAlerts = value) } }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Flip To Silence",
        subtitle = "Flip your phone to silence incoming calls",
        section = "OpenDial Configuration",
        keywords = "flip silence mute incoming call switch",
        content = {
            SwitchRow(
                title = "Flip To Silence",
                subtitle = "Flip your phone to silence incoming calls",
                iconRes = R.drawable.vibration_fill,
                checked = vm.uiPrefs.flipToSilence,
                onCheckedChange = { value -> vm.updateUiPrefs { it.copy(flipToSilence = value) } }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Contact Image as Background",
        subtitle = "Use contact image (if available) as background when no custom background is assigned",
        section = "OpenDial Configuration",
        keywords = "contact image background call screen photo switch",
        content = {
            SwitchRow(
                title = "Contact Image as Background",
                subtitle = "Use contact image (if available) as background when no custom background is assigned",
                iconRes = R.drawable.person_book_fill,
                checked = vm.uiPrefs.contactImageBackground,
                onCheckedChange = { value -> vm.updateUiPrefs { it.copy(contactImageBackground = value) } }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Disable proximity sensor during calls",
        subtitle = "Keep the screen on while holding the phone to your ear",
        section = "OpenDial Configuration",
        keywords = "proximity sensor call screen off ear switch",
        content = {
            SwitchRow(
                title = "Disable proximity sensor during calls",
                checked = vm.uiPrefs.disableProximity,
                onCheckedChange = { value -> vm.updateUiPrefs { it.copy(disableProximity = value) } }
            )
        }
    ))

    // ---------------- Call ----------------
    entries.add(SettingsEntry(
        title = "Call pick gesture",
        subtitle = answerGestureLabel(dp.answerGesture),
        section = "Call",
        keywords = "call pick answer gesture swipe buttons slide incoming",
        content = {
            SettingRow(
                title = "Call pick gesture",
                subtitle = answerGestureLabel(dp.answerGesture),
                iconRes = R.drawable.swipe_fill,
                onClick = onOpenAnswerGesture
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Default SIM Card",
        subtitle = "Opens SIM picker when enabled",
        section = "Call",
        keywords = "default sim card dual sim ask call",
        content = {
            SettingRow(
                title = "Default SIM Card",
                subtitle = "Opens SIM picker when enabled",
                iconRes = R.drawable.sim_card_2_fill,
                onClick = { simDialog = true }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Callback SIM check",
        subtitle = "Check the SIM card before calling back",
        section = "Call",
        keywords = "callback sim check call back switch",
        content = {
            SwitchRow(
                title = "Callback SIM check",
                subtitle = "Check the SIM card before calling back",
                iconRes = R.drawable.safety_check_fill,
                checked = vm.uiPrefs.callbackSimCheck,
                onCheckedChange = { value -> vm.updateUiPrefs { it.copy(callbackSimCheck = value) } }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Vibrate on call connect",
        subtitle = "Short pulse when an outgoing call is answered",
        section = "Call",
        keywords = "vibrate connect outgoing answer haptic",
        content = {
            SwitchRow(
                title = "Vibrate on call connect",
                subtitle = "Short pulse when an outgoing call is answered",
                iconRes = R.drawable.ic_vibration,
                checked = vm.uiPrefs.vibrateOnConnect,
                onCheckedChange = { value ->
                    vm.updateUiPrefs { it.copy(vibrateOnConnect = value) }
                    vm.updateSettings { it.copy(vibrateOnAnswer = value) }
                }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Vibrate on call disconnect",
        subtitle = "Double pulse when a connected call ends",
        section = "Call",
        keywords = "vibrate disconnect hangup end haptic",
        content = {
            SwitchRow(
                title = "Vibrate on call disconnect",
                subtitle = "Double pulse when a connected call ends",
                iconRes = R.drawable.vibration_fill,
                checked = vm.uiPrefs.vibrateOnDisconnect,
                onCheckedChange = { value -> vm.updateUiPrefs { it.copy(vibrateOnDisconnect = value) } }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Call time limit",
        subtitle = if (vm.uiPrefs.callLimitMinutes <= 0) "Off" else "Beep & auto-hangup at ${vm.uiPrefs.callLimitMinutes} min",
        section = "Call",
        keywords = "call timer limit auto hangup beep duration cut",
        content = {
            SettingRow(
                title = "Call time limit",
                subtitle = if (vm.uiPrefs.callLimitMinutes <= 0) "Off" else "Beep & auto-hangup at ${vm.uiPrefs.callLimitMinutes} min",
                iconRes = R.drawable.ic_alarm,
                onClick = { callLimitDialog = true }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Raise to ear to answer",
        subtitle = "Automatically answer incoming calls when lifted to your ear",
        section = "Call",
        keywords = "raise ear proximity auto answer sensor",
        content = {
            SwitchRow(
                title = "Raise to ear to answer",
                subtitle = "Automatically answer incoming calls when lifted to your ear",
                iconRes = R.drawable.phone_callback_fill,
                checked = vm.uiPrefs.raiseToEarAnswer,
                onCheckedChange = { value -> vm.updateUiPrefs { it.copy(raiseToEarAnswer = value) } }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Lock Recordings & Notes",
        subtitle = "Require phone PIN, pattern or biometric to open private Notes & Recordings",
        section = "Call",
        keywords = "app lock pin biometric password notes recordings privacy",
        content = {
            SwitchRow(
                title = "Lock Recordings & Notes",
                subtitle = "Uses your phone's built-in screen lock",
                iconRes = R.drawable.ic_lock,
                checked = vm.uiPrefs.lockPrivateSections,
                onCheckedChange = { value ->
                    if (!value && vm.uiPrefs.lockPrivateSections) {
                        requirePrivateAccess {
                            vm.updateUiPrefs { it.copy(lockPrivateSections = false) }
                        }
                    } else {
                        vm.updateUiPrefs { it.copy(lockPrivateSections = value) }
                    }
                }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "SIM ringtones",
        subtitle = "Choose the ringtone used for calls",
        section = "Call",
        keywords = "sim ringtones ringtone sound call",
        content = {
            SettingRow(
                title = "SIM ringtones",
                subtitle = "Choose the ringtone used for calls",
                iconRes = R.drawable.notifications_active_fill,
                onClick = onOpenPersonalize
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Use OpenDial Ringtone",
        subtitle = "Play custom contact, group, profile, or app ringtone files instead of the system ringtone",
        section = "Call",
        keywords = "opendial ringtone ringtone sound switch",
        content = {
            SwitchRow(
                title = "Use OpenDial Ringtone",
                subtitle = "Play custom contact, group, profile, or app ringtone files instead of the system ringtone",
                iconRes = R.drawable.phonelink_ring_fill,
                checked = dp.appRingerEnabled,
                onCheckedChange = { value ->
                    vm.updateSettings { it.copy(appRingerEnabled = value) }
                }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Sound & vibration",
        subtitle = "Manage system sound and vibration for calls",
        section = "Call",
        keywords = "sound vibration system ringtone ring volume calls",
        content = {
            SettingRow(
                title = "Sound & vibration",
                subtitle = "Manage system sound and vibration for calls",
                iconRes = R.drawable.notifications_active_fill,
                onClick = {
                    launchSystem(Intent(Settings.ACTION_SOUND_SETTINGS), "Could not open sound settings")
                }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Quick responses",
        subtitle = "Edit quick responses for rejecting calls",
        section = "Call",
        keywords = "quick responses reject message sms text call",
        content = {
            SettingRow(
                title = "Quick responses",
                subtitle = "Edit quick responses for rejecting calls",
                iconRes = R.drawable.chat_fill,
                onClick = { quickResponsesDialog = true }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Blocked numbers",
        subtitle = "Manage blocked numbers",
        section = "Call",
        keywords = "blocked numbers block spam blacklist call screening",
        content = {
            SettingRow(
                title = "Blocked numbers",
                subtitle = "Manage blocked numbers",
                iconRes = R.drawable.block_fill,
                onClick = onOpenBlocked
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Call Bubble",
        subtitle = "Coming soon / unavailable in this build",
        section = "Call",
        keywords = "call bubble floating popup overlay call",
        content = {
            SettingRow(
                title = "Call Bubble",
                subtitle = "Coming soon / unavailable in this build",
                iconRes = R.drawable.bubbles_fill,
                onClick = { bubbleDialog = true }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Manage Speed Dial",
        subtitle = "Assign speed dial keys 2–9",
        section = "Call",
        keywords = "manage speed dial speed dial keys 2 9 favourites call",
        content = {
            SettingRow(
                title = "Manage Speed Dial",
                subtitle = "Assign speed dial keys 2–9",
                iconRes = R.drawable.dialpad_fill_pref,
                onClick = onOpenSpeedDial
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Call waiting sound",
        subtitle = "Choose the sound played for call waiting",
        section = "Call",
        keywords = "call waiting sound beep vibrate silent call",
        content = {
            SettingRow(
                title = "Call waiting sound",
                subtitle = "Choose the sound played for call waiting",
                iconRes = R.drawable.ring_volume_fill,
                onClick = onOpenPersonalize
            )
        }
    ))

    // ---------------- Others ----------------
    entries.add(SettingsEntry(
        title = "Calling accounts",
        subtitle = "Manage calling accounts in system settings",
        section = "Others",
        keywords = "calling accounts sip phone account system",
        content = {
            SettingRow(
                title = "Calling accounts",
                onClick = {
                    launchSystem(
                        Intent("android.telecom.action.CHANGE_PHONE_ACCOUNTS"),
                        "Calling accounts are not available on this device"
                    )
                }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Accessibility",
        subtitle = "Open system accessibility settings",
        section = "Others",
        keywords = "accessibility system settings",
        content = {
            SettingRow(
                title = "Accessibility",
                onClick = {
                    launchSystem(
                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
                        "Could not open accessibility settings"
                    )
                }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Other settings",
        subtitle = "Change default phone app and system call settings",
        section = "Others",
        keywords = "other settings default phone app system call settings default apps",
        content = {
            SettingRow(
                title = "Other settings",
                subtitle = "Change default phone app and system call settings",
                onClick = {
                    launchSystem(
                        Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
                        "Could not open Android default apps settings"
                    )
                }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Clear cache",
        subtitle = "Clear temporary files and free up storage",
        section = "Others",
        keywords = "clear cache temporary files storage free up space",
        content = {
            SettingRow(
                title = "Clear cache",
                subtitle = "Clear temporary files and free up storage",
                onClick = {
                    val appContext = context.applicationContext
                    scope.launch {
                        val cleared = withContext(Dispatchers.IO) {
                            try {
                                appContext.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                                true
                            } catch (_: Exception) {
                                false
                            }
                        }
                        Toast.makeText(
                            appContext,
                            if (cleared) "Cache cleared" else "Could not clear cache",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        }
    ))
    entries.add(SettingsEntry(
        title = "Miscellaneous",
        subtitle = "Recently deleted, privacy and about OpenDial",
        section = "Others",
        keywords = "miscellaneous recently deleted privacy about restore default settings reset",
        content = {
            SettingRow(
                title = "Miscellaneous",
                subtitle = "Recently deleted, privacy and about OpenDial",
                onClick = { miscDialog = true }
            )
        }
    ))

    // ---------------- Setup status (only when something needs attention) ----------------
    if (!vm.isDefaultDialer || missing.isNotEmpty() || !vm.isCallScreeningRole) {
        if (!vm.isDefaultDialer) {
            entries.add(SettingsEntry(
                title = "Default phone app",
                subtitle = "Tap to make OpenDial your default dialer (needed for call screen, blocking and call log editing)",
                section = "Setup",
                keywords = "default phone app dialer setup role",
                content = {
                    SettingRow(
                        title = "Default phone app",
                        subtitle = "Tap to make OpenDial your default dialer (needed for call screen, blocking and call log editing)",
                        iconRes = R.drawable.settings_fill,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = onRequestDefaultDialer
                    )
                }
            ))
        }
        if (missing.isNotEmpty()) {
            entries.add(SettingsEntry(
                title = "Permissions needed",
                subtitle = "Missing ${missing.size}: ${missing.joinToString(", ") { it.substringAfterLast('.') }}",
                section = "Setup",
                keywords = "permissions needed missing access setup contacts phone call log",
                content = {
                    SettingRow(
                        title = "Permissions needed",
                        subtitle = "Missing ${missing.size}: ${missing.joinToString(", ") { it.substringAfterLast('.') }}",
                        iconRes = R.drawable.safety_check_fill,
                        iconTint = MaterialTheme.colorScheme.error,
                        onClick = onRequestPermissions
                    )
                }
            ))
        }
        if (!vm.isCallScreeningRole) {
            entries.add(SettingsEntry(
                title = "Call screening access",
                subtitle = "Needed to reject blocked numbers and profile rules",
                section = "Setup",
                keywords = "call screening access role blocked numbers profile setup",
                content = {
                    SettingRow(
                        title = "Call screening access",
                        subtitle = "Needed to reject blocked numbers and profile rules",
                        iconRes = R.drawable.safety_check_fill,
                        iconTint = MaterialTheme.colorScheme.error,
                        onClick = onRequestCallScreening
                    )
                }
            ))
        }
    }

    val query = searchQuery.trim()
    val visible = if (query.isEmpty()) {
        entries.filter { !it.searchOnly }
    } else {
        entries.filter { entry ->
            SettingsSearch.matches(query, entry.title, entry.subtitle, entry.section, entry.keywords)
        }
    }
    val grouped = LinkedHashMap<String, MutableList<SettingsEntry>>()
    visible.forEach { entry ->
        grouped.getOrPut(entry.section) { mutableListOf() }.add(entry)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        TopBar(title = "Settings", onBack = onBack)
        SettingsSearchField(query = searchQuery, onQueryChange = { searchQuery = it })
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            if (visible.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "No settings found for \"$query\"",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Try words like \"dial pad\", \"theme\", \"backup\", \"tone\" or \"blocked\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                grouped.forEach { (section, sectionEntries) ->
                    SettingsSection(section)
                    sectionEntries.forEach { entry -> entry.content() }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "OpenDial ${BuildConfigInfo.VERSION_NAME} · GPL-3.0 · no ads · no internet permission",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }

    if (themeDialog) {
        SettingsPickerDialog(
            title = "Theme",
            options = listOf(
                "System default" to { vm.updateThemeMode("system") },
                "Light" to { vm.updateThemeMode("light") },
                "Dark" to { vm.updateThemeMode("dark") }
            ),
            onDismiss = { themeDialog = false }
        )
    }
    if (blurDialog) {
        SettingsPickerDialog(
            title = "Call screen blur",
            options = listOf(
                "Turned off" to { vm.updateSettings { it.copy(blurRadius = 0) } },
                "Low" to { vm.updateSettings { it.copy(blurRadius = 3) } },
                "Medium" to { vm.updateSettings { it.copy(blurRadius = 8) } },
                "High" to { vm.updateSettings { it.copy(blurRadius = 16) } }
            ),
            onDismiss = { blurDialog = false }
        )
    }
    if (incomingDialog) {
        SettingsPickerDialog(
            title = "Display Incoming Call As",
            options = listOf(
                "Full screen" to { vm.updateSettings { it.copy(callScreenEnabled = true) } },
                "Notification" to { vm.updateSettings { it.copy(callScreenEnabled = false) } }
            ),
            onDismiss = { incomingDialog = false }
        )
    }
    if (languageDialog) {
        SettingsPickerDialog(
            title = "App language",
            options = listOf("English" to {}),
            onDismiss = { languageDialog = false }
        )
    }
    if (callLimitDialog) {
        SettingsPickerDialog(
            title = "Call time limit (auto-hangup)",
            options = listOf(0, 5, 10, 15, 30, 60).map { mins ->
                val label = if (mins == 0) "Off" else "$mins minutes"
                label to { vm.updateUiPrefs { it.copy(callLimitMinutes = mins) } }
            },
            onDismiss = { callLimitDialog = false }
        )
    }
    if (tabsDialog) {
        val initialCfg = com.danish.opendial.util.TabConfig.normalize(
            com.danish.opendial.util.TabConfig.decodeOrder(vm.uiPrefs.tabOrder),
            com.danish.opendial.util.TabConfig.decodeHidden(vm.uiPrefs.hiddenTabs),
            vm.uiPrefs.defaultTab
        )
        var draftCfg by remember { mutableStateOf(initialCfg) }
        AlertDialog(
            onDismissRequest = { tabsDialog = false },
            title = { Text("Customize home tabs") },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text(
                        "Reorder, hide, or pick the startup tab. At least one tab stays visible.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    draftCfg.order.forEachIndexed { index, tab ->
                        val visible = tab !in draftCfg.hidden
                        val isDefault = draftCfg.effectiveDefaultTab == tab
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.Checkbox(
                                checked = visible,
                                onCheckedChange = {
                                    draftCfg = com.danish.opendial.util.TabConfig.toggleVisibility(draftCfg, tab)
                                }
                            )
                            Text(
                                text = com.danish.opendial.util.TabConfig.labelFor(tab),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (isDefault) FontWeight.SemiBold else FontWeight.Normal
                            )
                            IconButton(
                                enabled = visible && !isDefault,
                                onClick = {
                                    draftCfg = com.danish.opendial.util.TabConfig.normalize(
                                        draftCfg.order, draftCfg.hidden, tab
                                    )
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (isDefault) R.drawable.ic_star_fill else R.drawable.ic_star_outline
                                    ),
                                    contentDescription = if (isDefault) "Default tab" else "Set as default tab",
                                    tint = if (isDefault) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (index > 0) {
                                IconButton(
                                    onClick = { draftCfg = com.danish.opendial.util.TabConfig.moveUp(draftCfg, tab) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_expand_less_22px),
                                        contentDescription = "Move up",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                Spacer(Modifier.size(32.dp))
                            }
                            if (index < draftCfg.order.lastIndex) {
                                IconButton(
                                    onClick = { draftCfg = com.danish.opendial.util.TabConfig.moveDown(draftCfg, tab) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_expand_more_22px),
                                        contentDescription = "Move down",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                Spacer(Modifier.size(32.dp))
                            }
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { tabsDialog = false }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.updateUiPrefs {
                            it.copy(
                                tabOrder = com.danish.opendial.util.TabConfig.encodeOrder(draftCfg.order),
                                hiddenTabs = com.danish.opendial.util.TabConfig.encodeHidden(draftCfg.hidden),
                                defaultTab = draftCfg.effectiveDefaultTab
                            )
                        }
                        tabsDialog = false
                    }
                ) { Text("Save") }
            }
        )
    }
    if (quickResponsesDialog) {
        QuickResponsesEditorDialog(
            initial = com.danish.opendial.data.CustomizationStore.resolveQuickRejectMessages(
                vm.custom.settings.quickRejectMessages
            ),
            onSave = { updated ->
                vm.saveQuickRejectMessages(updated)
                quickResponsesDialog = false
            },
            onReset = {
                vm.saveQuickRejectMessages(emptyList())
                quickResponsesDialog = false
            },
            onDismiss = { quickResponsesDialog = false }
        )
    }
    if (bubbleDialog) {
        AlertDialog(
            onDismissRequest = { bubbleDialog = false },
            title = { Text("Call Bubble") },
            text = {
                Text("A floating call bubble needs the display-over-other-apps permission and is not included in this offline build.")
            },
            confirmButton = {
                TextButton(onClick = { bubbleDialog = false }) { Text("OK") }
            }
        )
    }
    if (simDialog) {
        AlertDialog(
            onDismissRequest = { simDialog = false },
            title = { Text("Default SIM Card") },
            text = {
                Text("Android asks which SIM to use for each call. You can change the default SIM in the system SIM settings.")
            },
            confirmButton = {
                TextButton(onClick = {
                    simDialog = false
                    launchSystem(Intent(Settings.ACTION_WIRELESS_SETTINGS), "Could not open SIM settings")
                }) { Text("Open SIM settings") }
            },
            dismissButton = {
                TextButton(onClick = { simDialog = false }) { Text("Cancel") }
            }
        )
    }
    if (miscDialog) {
        SettingsPickerDialog(
            title = "Miscellaneous",
            options = listOf(
                "Recently deleted" to onOpenRecentlyDeleted,
                "Privacy policy" to onOpenPrivacy,
                "About OpenDial" to onOpenAbout,
                "Restore default settings" to { confirmReset = true }
            ),
            onDismiss = { miscDialog = false }
        )
    }
    infoDialog?.let { (title, message) ->
        AlertDialog(
            onDismissRequest = { infoDialog = null },
            title = { Text(title) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { infoDialog = null }) { Text("OK") }
            }
        )
    }
    if (confirmReset) {
        ConfirmDialog(
            title = "Restore default settings?",
            message = "Call screen, background, blur, tint, answering style, call pick gesture, dial pad size and style, accent colour, app icon, auto redial and voicemail settings return to defaults. Contacts, groups, profiles, blocked numbers, notes and favourites are kept.",
            confirmLabel = "Reset",
            onConfirm = {
                vm.resetDefaultSettings()
                confirmReset = false
            },
            onDismiss = { confirmReset = false }
        )
    }
}

@Composable
fun AppearanceScreen(vm: DialerViewModel, onBack: () -> Unit) {
    val current = vm.themeMode
    val prefs = vm.uiPrefs
    val supportsDynamic = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
    val currentAccent = normalizeAccent(prefs.accentColor)
    val themeSummary = when (current) {
        "dark" -> if (prefs.blackTheme) "AMOLED" else "Dark"
        "light" -> "Light"
        else -> "System"
    }
    val colorSummary = if (prefs.dynamicColor && supportsDynamic) "Material You" else accentLabel(prefs.accentColor)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Appearance & Look", onBack = onBack)
        LivePreviewCard(
            label = "Live preview · $themeSummary · $colorSummary · ${UiStyleConfig.cardStyleLabel(prefs.listCardStyle)} · ${UiStyleConfig.densityLabel(prefs.uiDensity)}",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            frameWidth = 178.dp
        ) {
            ThemeLivePreview()
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 36.dp)
        ) {
            SettingsSection("Theme mode")
            AppearanceSegmentedRow(
                options = listOf("system" to "System", "light" to "Light", "dark" to "Dark"),
                selected = current,
                onSelect = { vm.updateThemeMode(it) }
            )
            SwitchRow(
                title = "AMOLED pure black",
                subtitle = "True #000000 surfaces in Dark mode for OLED battery savings",
                checked = prefs.blackTheme,
                onCheckedChange = { value -> vm.updateUiPrefs { it.copy(blackTheme = value) } }
            )

            SettingsSection("Colours")
            if (supportsDynamic) {
                SwitchRow(
                    title = "Material You (wallpaper colours)",
                    subtitle = "Automatically tint OpenDial using your Android wallpaper",
                    checked = prefs.dynamicColor,
                    onCheckedChange = { value -> vm.updateUiPrefs { it.copy(dynamicColor = value) } }
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AccentPalettes.forEach { spec ->
                    val selected = !prefs.dynamicColor && spec.id == currentAccent
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                vm.updateUiPrefs { it.copy(dynamicColor = false, accentColor = spec.id) }
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(spec.accent)
                                .then(
                                    if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    painterResource(R.drawable.ic_check_circle),
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            spec.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            SettingsSection("List & card style")
            AppearanceSegmentedRow(
                options = UiStyleConfig.CARD_STYLE_OPTIONS.map { it to UiStyleConfig.cardStyleLabel(it) },
                selected = UiStyleConfig.normalizeCardStyle(prefs.listCardStyle),
                onSelect = { value -> vm.updateUiPrefs { it.copy(listCardStyle = value) } }
            )
            Text(
                "Applies to Recents, Contacts, Favourites and Notes. Choose Minimal for classic flat rows, Cards for rounded separation, or Glass for translucent sheen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            SettingsSection("Density (spacing & avatar size)")
            AppearanceSegmentedRow(
                options = UiStyleConfig.DENSITY_OPTIONS.map { it to UiStyleConfig.densityLabel(it) },
                selected = UiStyleConfig.normalizeDensity(prefs.uiDensity),
                onSelect = { value -> vm.updateUiPrefs { it.copy(uiDensity = value) } }
            )

            SettingsSection("Corner roundness")
            AppearanceSegmentedRow(
                options = UiStyleConfig.CORNER_STYLE_OPTIONS.map { it to UiStyleConfig.cornerStyleLabel(it) },
                selected = UiStyleConfig.normalizeCornerStyle(prefs.uiCornerStyle),
                onSelect = { value -> vm.updateUiPrefs { it.copy(uiCornerStyle = value) } }
            )

            SettingsSection("Text size")
            AppearanceSegmentedRow(
                options = UiStyleConfig.FONT_SCALE_OPTIONS.map { it to UiStyleConfig.fontScaleLabel(it) },
                selected = UiStyleConfig.normalizeFontScale(prefs.uiFontScale),
                onSelect = { value -> vm.updateUiPrefs { it.copy(uiFontScale = value) } }
            )

            SettingsSection("Bottom navigation bar")
            AppearanceSegmentedRow(
                options = listOf("floating" to "Floating pill", "standard" to "Standard"),
                selected = UiStyleConfig.normalizeBottomBar(prefs.bottomBarStyle),
                onSelect = { value -> vm.updateUiPrefs { it.copy(bottomBarStyle = value) } }
            )

            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = {
                    vm.updateThemeMode("system")
                    vm.updateUiPrefs {
                        it.copy(
                            blackTheme = false,
                            dynamicColor = false,
                            accentColor = "blue",
                            listCardStyle = UiStyleConfig.DEFAULT_CARD_STYLE,
                            uiDensity = UiStyleConfig.DEFAULT_DENSITY,
                            uiCornerStyle = UiStyleConfig.DEFAULT_CORNER_STYLE,
                            uiFontScale = UiStyleConfig.DEFAULT_FONT_SCALE,
                            bottomBarStyle = UiStyleConfig.DEFAULT_BOTTOM_BAR
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text("Reset look & feel to defaults")
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Tip: To reorder or hide home tabs, go to Settings › Customize tabs. Incoming call screen backgrounds, blur and pickup gestures live in Customize call screen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun AppearanceSegmentedRow(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainerHigh)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (id, label) ->
            val isSelected = selected == id
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) scheme.primaryContainer else Color.Transparent)
                    .clickable { onSelect(id) }
                    .padding(vertical = 10.dp, horizontal = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun BackupScreen(vm: DialerViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val requirePrivateAccess = LocalRequirePrivateAccess.current
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            vm.importBackup(uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Backup & restore", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("What is included", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    listOf(
                        "Favourites and their order, speed dial keys",
                        "Notes and their reminders",
                        "Theme, default call-screen background (gradient or image up to 4 MB)",
                        "Call status for contacts, contact/group/profile call-screen settings including gradients",
                        "Call groups and their members, time profiles with reject rules, blocked numbers",
                        "App settings: answering style, app icon, blur, tint, auto redial, voicemail, after-call summary",
                        "Recently deleted calls"
                    ).forEach { line ->
                        Row(Modifier.padding(vertical = 3.dp)) {
                            Icon(
                                painterResource(R.drawable.ic_check_circle),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(line, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Contacts and the system call log are not included. Picked ringtone, video ringtone, image and video files stay on this phone and are not embedded, so on another phone those fall back to defaults; built-in gradients, statuses, groups, profiles, blocks and all settings are restored.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    val launchExport = {
                        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                        try {
                            exportLauncher.launch("opendial-backup-$stamp.json")
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, "No file picker app available", Toast.LENGTH_SHORT).show()
                        }
                    }
                    if (vm.uiPrefs.lockPrivateSections) {
                        requirePrivateAccess(launchExport)
                    } else {
                        launchExport()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(painterResource(R.drawable.ic_storage), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Export backup")
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    val launchImport = {
                        try {
                            importLauncher.launch(arrayOf("*/*"))
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, "No file picker app available", Toast.LENGTH_SHORT).show()
                        }
                    }
                    if (vm.uiPrefs.lockPrivateSections) {
                        requirePrivateAccess(launchImport)
                    } else {
                        launchImport()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(painterResource(R.drawable.ic_backup), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Import backup")
            }
            Spacer(Modifier.height(16.dp))
            ZipBackupSection(vm = vm)
            Spacer(Modifier.height(12.dp))
            Text(
                "Backups are stored locally wherever you choose with Android's file picker. OpenDial has no internet permission, so nothing is uploaded. Backup files from OpenDial 1.0 are accepted and upgraded.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ZipBackupSection(vm: DialerViewModel) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val requirePrivateAccess = LocalRequirePrivateAccess.current
    var includeLogs by remember { mutableStateOf(true) }
    var includeMedia by remember { mutableStateOf(true) }
    var restoreLogs by remember { mutableStateOf(false) }
    var zipBusy by remember { mutableStateOf(false) }
    var zipStatus by remember { mutableStateOf<String?>(null) }

    val zipExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            zipBusy = true
            vm.exportZipBackup(
                uri = uri,
                includeMedia = includeMedia,
                includeCallLogs = includeLogs
            ) { res ->
                zipBusy = false
                val status = res.fold(
                    onSuccess = { "Full ZIP backup saved" },
                    onFailure = { "ZIP export failed: ${it.message}" }
                )
                zipStatus = status
                Toast.makeText(appContext, status, Toast.LENGTH_LONG).show()
            }
        }
    }
    val zipImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            zipBusy = true
            vm.importZipBackup(
                uri = uri,
                restoreCallLogs = restoreLogs
            ) { res ->
                zipBusy = false
                val status = res.fold(
                    onSuccess = { summary ->
                        "Restored backup (${summary.restoredMediaFiles} media, ${summary.restoredCallLogs} calls)"
                    },
                    onFailure = { "ZIP restore failed: ${it.message}" }
                )
                zipStatus = status
                Toast.makeText(appContext, status, Toast.LENGTH_LONG).show()
            }
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Text("Full ZIP Backup (Offline)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                "Includes settings, optional system call logs, and custom cropped backgrounds / trimmed ringtones.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Checkbox(checked = includeLogs, onCheckedChange = { includeLogs = it })
                Text("Include call logs in export", style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Checkbox(checked = includeMedia, onCheckedChange = { includeMedia = it })
                Text("Include custom media in export", style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Checkbox(checked = restoreLogs, onCheckedChange = { restoreLogs = it })
                Text("Restore call logs when importing ZIP", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !zipBusy,
                    onClick = {
                        val launchExport = {
                            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                            try {
                                zipExportLauncher.launch("opendial-full-$stamp.zip")
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, "No file picker app available", Toast.LENGTH_SHORT).show()
                            }
                        }
                        if (vm.uiPrefs.lockPrivateSections) {
                            requirePrivateAccess(launchExport)
                        } else {
                            launchExport()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(if (zipBusy) "Working..." else "Export ZIP") }
                OutlinedButton(
                    enabled = !zipBusy,
                    onClick = {
                        val launchImport = {
                            try {
                                zipImportLauncher.launch(arrayOf("application/zip", "*/*"))
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, "No file picker app available", Toast.LENGTH_SHORT).show()
                            }
                        }
                        if (vm.uiPrefs.lockPrivateSections) {
                            requirePrivateAccess(launchImport)
                        } else {
                            launchImport()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Import ZIP") }
            }
            zipStatus?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun RecentlyDeletedScreen(vm: DialerViewModel, onBack: () -> Unit) {
    var showRetention by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val days = vm.custom.settings.recentlyDeletedDays

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(
            title = "Recently deleted",
            onBack = onBack,
            actions = {
                if (vm.deletedCalls.isNotEmpty()) {
                    TextButton(onClick = { confirmClear = true }) {
                        Text("Clear all", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            SettingRow(
                title = "Keep deleted calls",
                subtitle = "$days day(s) · older entries are removed automatically",
                iconRes = R.drawable.ic_schedule,
                onClick = { showRetention = true }
            )
            if (vm.deletedCalls.isEmpty()) {
                Text(
                    "Nothing here. Calls you delete from Recents are kept here for $days days so you can restore them.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                )
            } else {
                vm.deletedCalls.forEach { entry ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        entry.cachedName?.takeIf { it.isNotBlank() } ?: entry.number.ifBlank { "Unknown" },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!entry.cachedName.isNullOrBlank()) {
                                        Text(entry.number, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        "${deletedTypeLabel(entry.type)} · ${PhoneUtils.formatCallDate(entry.date)}" +
                                            if (entry.durationSec > 0) " · ${PhoneUtils.formatDuration(entry.durationSec)}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "Deleted ${PhoneUtils.formatShortDateTime(entry.deletedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { vm.deleteDeletedCall(entry) }) {
                                    Icon(painterResource(R.drawable.ic_delete), contentDescription = "Delete permanently", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { vm.restoreDeletedCall(entry) },
                                    enabled = vm.hasCallLogPermission
                                ) { Text("Restore to call log") }
                            }
                        }
                    }
                }
                Text(
                    "Restoring inserts the call back into the system call log. If restore is not allowed, make OpenDial the default dialer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }

    if (showRetention) {
        AlertDialog(
            onDismissRequest = { showRetention = false },
            title = { Text("Keep deleted calls for") },
            text = {
                Column {
                    listOf(7, 30, 90, 365).forEach { option ->
                        RadioRow(
                            title = "$option days",
                            selected = days == option,
                            onClick = {
                                vm.updateSettings { it.copy(recentlyDeletedDays = option) }
                                vm.loadDeleted()
                                showRetention = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRetention = false }) { Text("Close") }
            }
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            title = "Clear recently deleted?",
            message = "Permanently remove all ${vm.deletedCalls.size} deleted call(s)? This cannot be undone.",
            confirmLabel = "Clear all",
            onConfirm = {
                vm.clearRecentlyDeleted()
                confirmClear = false
            },
            onDismiss = { confirmClear = false }
        )
    }
}

private fun deletedTypeLabel(type: Int): String = when (type) {
    android.provider.CallLog.Calls.INCOMING_TYPE -> "Incoming"
    android.provider.CallLog.Calls.OUTGOING_TYPE -> "Outgoing"
    android.provider.CallLog.Calls.MISSED_TYPE -> "Missed"
    android.provider.CallLog.Calls.REJECTED_TYPE -> "Rejected"
    android.provider.CallLog.Calls.VOICEMAIL_TYPE -> "Voicemail"
    else -> "Call"
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Privacy", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            PrivacyHeading("OpenDial works completely offline")
            PrivacyBody("OpenDial does not declare Android's INTERNET permission. The app cannot open network connections, so contacts, call history, notes, call statuses, call recordings, customizations and backups can never leave this phone through OpenDial.")
            PrivacyHeading("No ads, accounts or tracking")
            PrivacyBody("There are no advertisements, analytics libraries, crash reporters, sign-ups, subscriptions or referral programs. Every feature that other dialers charge for is available here for free.")
            PrivacyHeading("Permissions and why they are used")
            PrivacyBullet("Contacts", "Show names and photos for calls, pick contacts for favourites, groups and speed dial.")
            PrivacyBullet("Call log (read & write)", "Show Recents, delete selected calls into Recently deleted and restore them to the system call log.")
            PrivacyBullet("Phone", "Place calls, read call state and keep the ongoing-call notification in the notification panel while a call is active (Android phoneCall foreground service).")
            PrivacyBullet("Microphone (optional)", "Used only when you tap Record during an active call. Recordings are saved in OpenDial's private storage and never uploaded. Android blocks third-party apps from the direct call audio stream, so capture uses the microphone.")
            PrivacyBullet("Notifications", "Ongoing call notification, incoming call alerts, note reminders and the auto-redial countdown.")
            PrivacyBullet("Call screening role", "Reject blocked numbers and apply reject rules from active profiles. Screening runs locally.")
            PrivacyBullet("Vibration", "Vibrate on connect and for call waiting preferences.")
            PrivacyHeading("Where your data is stored")
            PrivacyBody("All app data lives in OpenDial's private storage on this device. Files you pick for backgrounds and ringtones are copied into private storage. Call recordings are saved in the app-specific Recordings folder and are removed when you delete them or uninstall the app. A backup file is written only to the location you choose through Android's file picker. Uninstalling OpenDial removes all app data.")
            PrivacyHeading("Online features replaced with local ones")
            PrivacyBody("Cloud backup is replaced by local JSON backup. Stock wallpaper downloads are replaced by built-in gradients and your own images or videos. Online OTP and caller-status services are not used; call status is set locally per contact. Sharing and feedback open the system share sheet or your email app, and only when you tap them.")
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PrivacyHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)
    )
}

@Composable
private fun PrivacyBody(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun PrivacyBullet(title: String, text: String) {
    Row(Modifier.padding(vertical = 4.dp)) {
        Icon(
            painterResource(R.drawable.ic_check_circle),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "About OpenDial", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFFF365A), Color(0xFFB3123A)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_icon_glyph_default),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(60.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text("OpenDial", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Version ${BuildConfigInfo.VERSION_NAME} (build ${BuildConfigInfo.VERSION_CODE})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "The full-featured dialer — free, open source and private.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingRow(
                        title = "Source code on GitHub",
                        subtitle = "github.com/Danish797035/opendial",
                        iconRes = R.drawable.ic_share,
                        onClick = {
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Danish797035/opendial"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (_: Exception) {
                            }
                        }
                    )
                    SettingRow(
                        title = "License",
                        subtitle = "GNU General Public License v3.0",
                        iconRes = R.drawable.ic_shield
                    )
                    SettingRow(
                        title = "No ads · No tracking · No internet permission",
                        subtitle = "Every feature is unlocked and free",
                        iconRes = R.drawable.ic_lock
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "OpenDial is an independent open-source rebuild inspired by the feature set and flow of Jolt Dialer. It contains no Jolt code, logos, trademarks or proprietary assets. Contact and call data stay on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
