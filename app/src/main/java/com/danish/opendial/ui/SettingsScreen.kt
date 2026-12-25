package com.danish.opendial.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.data.BackgroundType
import com.danish.opendial.ui.components.CallBackgroundView

@Composable
fun SettingsScreen(
    vm: DialerViewModel,
    onRequestDefaultDialer: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.setBackgroundFromUri(uri, BackgroundType.IMAGE)
    }
    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.setBackgroundFromUri(uri, BackgroundType.VIDEO)
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importBackup(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "setup") {
            SettingsCard(title = "Dialer setup", iconRes = R.drawable.ic_dialpad) {
                SettingsStatusRow(
                    title = "Default dialer",
                    subtitle = if (vm.isDefaultDialer) "OpenDial is the default dialer"
                    else "Not set yet — required for in-call screen",
                    done = vm.isDefaultDialer
                )
                if (!vm.isDefaultDialer) {
                    Button(
                        onClick = onRequestDefaultDialer,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Set OpenDial as default dialer") }
                    Spacer(Modifier.height(8.dp))
                }
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                SettingsStatusRow(
                    title = "Permissions",
                    subtitle = if (vm.missingCorePermissions.isEmpty())
                        "Contacts, call log, phone and notifications allowed"
                    else "${vm.missingCorePermissions.size} permission(s) still needed",
                    done = vm.missingCorePermissions.isEmpty()
                )
                if (vm.missingCorePermissions.isNotEmpty()) {
                    Button(
                        onClick = onRequestPermissions,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Allow permissions") }
                }
            }
        }

        item(key = "appearance") {
            SettingsCard(title = "Appearance", iconRes = R.drawable.ic_image) {
                ThemeOption(
                    label = "System default",
                    selected = vm.themeMode == "system",
                    onClick = { vm.updateThemeMode("system") }
                )
                ThemeOption(
                    label = "Light",
                    selected = vm.themeMode == "light",
                    onClick = { vm.updateThemeMode("light") }
                )
                ThemeOption(
                    label = "Dark",
                    selected = vm.themeMode == "dark",
                    onClick = { vm.updateThemeMode("dark") }
                )
            }
        }

        item(key = "background") {
            SettingsCard(title = "Call background", iconRes = R.drawable.ic_videocam) {
                Text(
                    text = "Show a photo or a looping video behind the in-call controls. Files are copied into OpenDial's private storage and never leave the phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                CallBackgroundView(
                    path = vm.background.path,
                    type = vm.background.type,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    allowVideo = true
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = when (vm.background.type) {
                        BackgroundType.NONE -> "No background selected (gradient)"
                        BackgroundType.IMAGE -> "Photo background"
                        BackgroundType.VIDEO -> "Video background (not included in backups)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { imagePicker.launch(arrayOf("image/*")) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_image),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Photo", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { videoPicker.launch(arrayOf("video/*")) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_videocam),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Video", maxLines = 1)
                    }
                }
                if (vm.background.type != BackgroundType.NONE) {
                    TextButton(
                        onClick = { vm.removeBackground() },
                        modifier = Modifier.align(Alignment.End)
                    ) { Text("Remove background") }
                }
            }
        }

        item(key = "backup") {
            SettingsCard(title = "Local backup & restore", iconRes = R.drawable.ic_backup) {
                Text(
                    text = "Export favourites, speed-dial keys, notes, theme and a small photo background (up to 4 MB) to a JSON file you choose. Video backgrounds are not included. Nothing is uploaded anywhere.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { exportLauncher.launch("opendial-backup.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_backup),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Export", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_refresh),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Restore", maxLines = 1)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Restoring replaces your current favourites, speed-dial keys, notes and background on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "privacy") {
            SettingsCard(title = "Privacy & about", iconRes = R.drawable.ic_shield) {
                InfoLine("No INTERNET permission — the app cannot send data anywhere")
                InfoLine("No ads, no analytics, no tracking, no backend account")
                InfoLine("Contacts, call log and notes stay on this device")
                InfoLine("Open source under the GNU GPL v3.0 licence")
                InfoLine("OpenDial 1.0.0 — clean-room alternative, not affiliated with any other dialer")
            }
        }

        item(key = "footer") {
            Text(
                text = "Built with Kotlin and Jetpack Compose.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    iconRes: Int,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsStatusRow(title: String, subtitle: String, done: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(if (done) R.drawable.ic_check else R.drawable.ic_info),
            contentDescription = null,
            tint = if (done) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.labelLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ThemeOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun InfoLine(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}
