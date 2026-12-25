package com.danish.opendial.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.danish.opendial.DialerViewModel
import com.danish.opendial.R
import com.danish.opendial.data.ContactItem
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.ui.components.EmptyState
import com.danish.opendial.ui.components.PermissionPrompt
import com.danish.opendial.ui.theme.CallGreen
import com.danish.opendial.ui.theme.StarAmber
import com.danish.opendial.util.PhoneUtils

@Composable
fun ContactsScreen(
    vm: DialerViewModel,
    onRequestPermissions: () -> Unit
) {
    if (!vm.hasContactsPermission) {
        PermissionPrompt(
            iconRes = R.drawable.ic_contacts,
            title = "Contacts access needed",
            message = "OpenDial reads your contacts on this device to show names, call them and let you pick favourites.",
            buttonText = "Allow permissions",
            onButtonClick = onRequestPermissions
        )
        return
    }

    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(vm.contacts, query) {
        val q = query.trim()
        if (q.isEmpty()) vm.contacts
        else {
            val digits = q.filter { it.isDigit() }
            vm.contacts.filter { c ->
                c.name.contains(q, ignoreCase = true) ||
                    c.number.contains(q, ignoreCase = true) ||
                    (digits.isNotEmpty() && c.normalized.contains(digits))
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("Search contacts") },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = "Clear search"
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${vm.contacts.size} contacts",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { vm.reloadContacts() }) {
                Icon(
                    painter = painterResource(R.drawable.ic_refresh),
                    contentDescription = "Refresh contacts",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when {
            vm.contacts.isEmpty() -> {
                Box(Modifier.weight(1f)) {
                    EmptyState(
                        iconRes = R.drawable.ic_person,
                        title = "No contacts found",
                        message = "Add contacts to your phone or refresh to load them again.",
                        actionLabel = "Refresh",
                        onAction = { vm.reloadContacts() }
                    )
                }
            }
            filtered.isEmpty() -> {
                Box(Modifier.weight(1f)) {
                    EmptyState(
                        iconRes = R.drawable.ic_search,
                        title = "No matches",
                        message = "Try a different name or number."
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { "${it.contactId}:${it.normalized}" }) { contact ->
                        ContactRow(
                            contact = contact,
                            isFavourite = vm.isFavourite(contact.number),
                            onCall = { PhoneUtils.call(context, contact.number) },
                            onToggleFavourite = { vm.toggleFavourite(contact) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactRow(
    contact: ContactItem,
    isFavourite: Boolean,
    onCall: () -> Unit,
    onToggleFavourite: () -> Unit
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
                name = contact.name,
                number = contact.number,
                contactId = contact.contactId,
                size = 46.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = contact.number,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleFavourite) {
                Icon(
                    painter = painterResource(
                        if (isFavourite) R.drawable.ic_star else R.drawable.ic_star_border
                    ),
                    contentDescription = if (isFavourite) "Remove favourite" else "Add favourite",
                    tint = if (isFavourite) StarAmber else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onCall) {
                Icon(
                    painter = painterResource(R.drawable.ic_call),
                    contentDescription = "Call ${contact.name}",
                    tint = CallGreen
                )
            }
        }
    }
}
