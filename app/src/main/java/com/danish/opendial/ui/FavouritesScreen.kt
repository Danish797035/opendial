package com.danish.opendial.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.data.Favourite
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.ui.components.ContactPickerDialog
import com.danish.opendial.ui.components.SectionTitle
import com.danish.opendial.ui.theme.CallGreen
import com.danish.opendial.ui.theme.StarAmber
import com.danish.opendial.util.PhoneUtils

@Composable
fun FavouritesScreen(
    vm: DialerViewModel,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current
    var showFavouritePicker by remember { mutableStateOf(false) }
    var speedPickerKey by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        if (vm.hasContactsPermission && vm.contacts.isEmpty()) vm.loadContacts()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "fav_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Favourites", Modifier.weight(1f))
                TextButton(onClick = {
                    if (!vm.hasContactsPermission) onRequestPermissions() else showFavouritePicker = true
                }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        if (vm.favourites.isEmpty()) {
            item(key = "fav_empty") {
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
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_star_border),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "No favourites yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Star a contact in the Contacts tab, or tap Add to pick one for one-tap calling.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(
                vm.favourites,
                key = { "fav:" + PhoneUtils.normalize(it.number).ifEmpty { it.number } }
            ) { favourite ->
                FavouriteRow(
                    favourite = favourite,
                    onCall = { PhoneUtils.call(context, favourite.number) },
                    onRemove = { vm.removeFavourite(favourite) }
                )
            }
        }

        item(key = "speed_header") {
            Column {
                Spacer(Modifier.height(8.dp))
                SectionTitle("Speed dial")
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Tap an empty key to assign a contact. Long-press 2–9 on the keypad to call.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "speed_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                (2..9).toList().chunked(4).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { key ->
                            val favourite = vm.speedDial[key]
                            SpeedDialTile(
                                keyNumber = key,
                                favourite = favourite,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val current = vm.speedDial[key]
                                    if (current != null) PhoneUtils.call(context, current.number)
                                    else if (!vm.hasContactsPermission) onRequestPermissions()
                                    else speedPickerKey = key
                                },
                                onClear = { vm.clearSpeedDial(key) }
                            )
                        }
                    }
                }
            }
        }

        item(key = "bottom_space") { Spacer(Modifier.height(16.dp)) }
    }

    if (showFavouritePicker) {
        ContactPickerDialog(
            contacts = vm.contacts,
            title = "Add favourite",
            onPick = {
                vm.addFavourite(it)
                showFavouritePicker = false
            },
            onDismiss = { showFavouritePicker = false }
        )
    }

    speedPickerKey?.let { key ->
        ContactPickerDialog(
            contacts = vm.contacts,
            title = "Speed dial $key",
            onPick = {
                vm.setSpeedDial(key, it)
                speedPickerKey = null
            },
            onDismiss = { speedPickerKey = null }
        )
    }
}

@Composable
private fun FavouriteRow(
    favourite: Favourite,
    onCall: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onCall)
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatar(
                name = favourite.name,
                number = favourite.number,
                contactId = favourite.contactId,
                size = 44.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = favourite.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = favourite.number,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onCall) {
                Icon(
                    painter = painterResource(R.drawable.ic_call),
                    contentDescription = "Call ${favourite.name}",
                    tint = CallGreen
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    painter = painterResource(R.drawable.ic_star),
                    contentDescription = "Remove favourite",
                    tint = StarAmber
                )
            }
        }
    }
}

@Composable
private fun SpeedDialTile(
    keyNumber: Int,
    favourite: Favourite?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onClear: () -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onClick)
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = keyNumber.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (favourite != null) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = favourite?.name ?: "Add",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (favourite != null) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
            if (favourite != null) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(30.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = "Clear speed dial $keyNumber",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
