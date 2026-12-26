package com.danish.opendial.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.danish.opendial.R
import com.danish.opendial.data.ContactsRepository
import com.danish.opendial.data.NotesRepository
import com.danish.opendial.ui.components.ContactAvatar
import com.danish.opendial.ui.components.TextEntryDialog
import com.danish.opendial.ui.theme.CallGreen
import com.danish.opendial.util.AfterCallState
import com.danish.opendial.util.PhoneUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AfterCallScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val summary = remember { AfterCallState.pending }
    val scope = rememberCoroutineScope()
    var showNote by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        AfterCallState.pending = null
        if (summary == null) onDone()
    }
    if (summary == null) return

    val contact = remember(summary.number) {
        runCatching { ContactsRepository.findContactByNumber(context, summary.number) }.getOrNull()
    }
    val title = summary.name?.takeIf { it.isNotBlank() } ?: contact?.name ?: summary.number

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(28.dp))
            Text(
                "Call ended",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(CallGreen.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_check_circle),
                    contentDescription = null,
                    tint = CallGreen,
                    modifier = Modifier.size(40.dp)
                )
            }
            Spacer(Modifier.height(18.dp))
            ContactAvatar(
                name = title,
                number = summary.number,
                contactId = contact?.contactId ?: -1L,
                size = 72.dp
            )
            Spacer(Modifier.height(12.dp))
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            if (title != summary.number) {
                Spacer(Modifier.height(2.dp))
                Text(
                    summary.number,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (summary.durationSec > 0) {
                    "Duration ${PhoneUtils.formatDuration(summary.durationSec)}"
                } else if (summary.wasOutgoing) {
                    "Call not connected"
                } else {
                    "No duration recorded"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = {
                    PhoneUtils.call(context, summary.number)
                    onDone()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(painterResource(R.drawable.ic_call), contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Call again")
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { showNote = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(painterResource(R.drawable.ic_notes), contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add note")
            }
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = onDone,
                modifier = Modifier.padding(bottom = 16.dp)
            ) { Text("Done") }
        }
    }

    if (showNote) {
        TextEntryDialog(
            title = "Add note",
            label = "Write a note for this call",
            confirmLabel = "Save",
            onConfirm = { text ->
                scope.launch {
                    withContext(Dispatchers.IO) {
                        NotesRepository.get(context).insert(summary.number, title, text)
                    }
                    Toast.makeText(context, "Note saved", Toast.LENGTH_SHORT).show()
                }
                showNote = false
            },
            onDismiss = { showNote = false }
        )
    }
}
