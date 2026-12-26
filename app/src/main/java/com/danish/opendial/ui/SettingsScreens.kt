package com.danish.opendial.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.danish.opendial.BuildConfigInfo
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.data.RecentlyDeletedRepository
import com.danish.opendial.ui.components.ConfirmDialog
import com.danish.opendial.ui.components.EmptyState
import com.danish.opendial.ui.components.RadioRow
import com.danish.opendial.ui.components.SettingRow
import com.danish.opendial.ui.components.TopBar
import com.danish.opendial.util.AppIcons
import com.danish.opendial.util.PhoneUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun SettingsSection(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp)
    )
}

@Composable
fun SettingsScreen(
    vm: DialerViewModel,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenRecentlyDeleted: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenPersonalize: () -> Unit,
    onOpenManageCalls: () -> Unit,
    onOpenAfterCall: () -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestCallScreening: () -> Unit
) {
    val context = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }
    val missing = vm.missingCorePermissions

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Settings", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            SettingsSection("Setup")
            if (vm.isDefaultDialer) {
                SettingRow(
                    title = "Default dialer",
                    subtitle = "OpenDial is your default dialer · call screen, blocking and call log editing enabled",
                    iconRes = R.drawable.ic_check_circle,
                    iconTint = MaterialTheme.colorScheme.primary
                )
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            "Make OpenDial your default dialer",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Required for the in-call screen, blocking calls and editing the call log. OpenDial still works as a normal dialer without it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = onRequestDefaultDialer) { Text("Set as default dialer") }
                    }
                }
            }
            if (missing.isNotEmpty()) {
                SettingRow(
                    title = "Permissions needed",
                    subtitle = "Missing ${missing.size} permission(s): ${missing.joinToString(", ") { it.substringAfterLast('.') }}",
                    iconRes = R.drawable.ic_shield,
                    iconTint = MaterialTheme.colorScheme.error,
                    onClick = onRequestPermissions
                )
            } else {
                SettingRow(
                    title = "Permissions",
                    subtitle = "Contacts, call log, phone, notifications granted",
                    iconRes = R.drawable.ic_check_circle
                )
            }
            SettingRow(
                title = "Call screening access",
                subtitle = if (vm.isCallScreeningRole) "Granted · blocked numbers and profile reject rules are active"
                else "Not granted · needed to reject blocked numbers and profile rules",
                iconRes = R.drawable.ic_shield,
                iconTint = if (vm.isCallScreeningRole) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                onClick = onRequestCallScreening
            )

            SettingsSection("Calls & customization")
            SettingRow(
                title = "Customize call screen",
                subtitle = "Backgrounds, videos, blur, tint, call screen options",
                iconRes = R.drawable.ic_wallpaper,
                onClick = onOpenCustomize
            )
            SettingRow(
                title = "Personalize",
                subtitle = "Answering style, app icon, app ringer, call waiting sound",
                iconRes = R.drawable.ic_palette,
                onClick = onOpenPersonalize
            )
            SettingRow(
                title = "Manage calls",
                subtitle = "Profiles, groups, blocked numbers, auto redial, speed dial",
                iconRes = R.drawable.ic_style,
                onClick = onOpenManageCalls
            )
            SettingRow(
                title = "After Call Options",
                subtitle = "Voicemail number, after-call summary",
                iconRes = R.drawable.ic_voicemail,
                onClick = onOpenAfterCall
            )

            SettingsSection("App")
            SettingRow(
                title = "Appearance",
                subtitle = when (vm.themeMode) {
                    "dark" -> "Dark"
                    "light" -> "Light"
                    else -> "System default"
                },
                iconRes = R.drawable.ic_dark_mode,
                onClick = onOpenAppearance
            )
            SettingRow(
                title = "Backup & restore",
                subtitle = "Local JSON backup via the system file picker",
                iconRes = R.drawable.ic_backup,
                onClick = onOpenBackup
            )
            SettingRow(
                title = "Recently deleted",
                subtitle = "${vm.deletedCalls.size} deleted call(s) · kept for ${vm.custom.settings.recentlyDeletedDays} days",
                iconRes = R.drawable.ic_delete,
                onClick = onOpenRecentlyDeleted
            )
            SettingRow(
                title = "Restore default settings",
                subtitle = "Reset call screen, theme, answering style and app icon. Contacts, groups, profiles and blocks stay.",
                iconRes = R.drawable.ic_refresh,
                onClick = { confirmReset = true }
            )
            SettingRow(
                title = "Share OpenDial",
                subtitle = "Tell a friend about this free and private dialer",
                iconRes = R.drawable.ic_share,
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "OpenDial – free & private dialer")
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "OpenDial is a full-featured, offline, open-source dialer with no ads and no internet permission: https://github.com/Danish797035/opendial"
                        )
                    }
                    try {
                        context.startActivity(Intent.createChooser(send, "Share OpenDial"))
                    } catch (_: Exception) {
                    }
                }
            )
            SettingRow(
                title = "Privacy",
                subtitle = "No internet permission · no ads · no tracking",
                iconRes = R.drawable.ic_lock,
                onClick = onOpenPrivacy
            )
            SettingRow(
                title = "About OpenDial",
                subtitle = "Version ${BuildConfigInfo.VERSION_NAME} · GPL-3.0 · source code",
                iconRes = R.drawable.ic_info,
                onClick = onOpenAbout
            )
        }
    }

    if (confirmReset) {
        ConfirmDialog(
            title = "Restore default settings?",
            message = "Call screen, background, blur, tint, answering style, app icon, auto redial and voicemail settings return to defaults. Contacts, groups, profiles, blocked numbers, notes and favourites are kept.",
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopBar(title = "Appearance", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            SettingsSection("Theme")
            RadioRow(
                title = "System default",
                subtitle = "Follow the phone's light or dark mode",
                selected = current == "system",
                onClick = { vm.updateThemeMode("system") }
            )
            RadioRow(
                title = "Light",
                subtitle = "White surfaces with rose accent",
                selected = current == "light",
                onClick = { vm.updateThemeMode("light") }
            )
            RadioRow(
                title = "Dark",
                subtitle = "Dark surfaces with rose accent",
                selected = current == "dark",
                onClick = { vm.updateThemeMode("dark") }
            )
            SettingsSection("Accent")
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFFFF365A), Color(0xFFB3123A))))
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Rose", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text("#FF365A", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                "The call screen background, blur and tint can be changed in Customize call screen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun BackupScreen(vm: DialerViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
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
                    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                    exportLauncher.launch("opendial-backup-$stamp.json")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(painterResource(R.drawable.ic_storage), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Export backup")
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(painterResource(R.drawable.ic_backup), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Import backup")
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Backups are plain JSON files written wherever you choose with Android's file picker. OpenDial has no internet permission, so nothing is uploaded. Backup files from OpenDial 1.0 are accepted and upgraded.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
            PrivacyBody("OpenDial does not declare Android's INTERNET permission. The app cannot open network connections, so contacts, call history, notes, call statuses, customizations and backups can never leave this phone through OpenDial.")
            PrivacyHeading("No ads, accounts or tracking")
            PrivacyBody("There are no advertisements, analytics libraries, crash reporters, sign-ups, subscriptions or referral programs. Every feature that other dialers charge for is available here for free.")
            PrivacyHeading("Permissions and why they are used")
            PrivacyBullet("Contacts", "Show names and photos for calls, pick contacts for favourites, groups and speed dial.")
            PrivacyBullet("Call log (read & write)", "Show Recents, delete selected calls into Recently deleted and restore them to the system call log.")
            PrivacyBullet("Phone", "Place calls and read call state. No call recordings are made.")
            PrivacyBullet("Notifications", "Ongoing call notification, note reminders and the auto-redial countdown.")
            PrivacyBullet("Call screening role", "Reject blocked numbers and apply reject rules from active profiles. Screening runs locally.")
            PrivacyBullet("Vibration", "Vibrate on connect and for call waiting preferences.")
            PrivacyHeading("Where your data is stored")
            PrivacyBody("All app data lives in OpenDial's private storage on this device. Files you pick for backgrounds and ringtones are copied into private storage. A backup file is written only to the location you choose through Android's file picker. Uninstalling OpenDial removes all app data.")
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
