package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.EventRoomMessage
import com.example.data.model.EventRsvp
import com.example.data.model.LiveEvent
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraPrimaryButton
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.VipGold
import kotlinx.coroutines.flow.Flow

@Composable
fun LiveEventRoomScreen(
    event: LiveEvent,
    currentUserId: String,
    currentUserName: String,
    rsvpsFlow: Flow<List<EventRsvp>>,
    messagesFlow: Flow<List<EventRoomMessage>>,
    onSetRsvp: (status: String) -> Unit,
    onSendMessage: (body: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val rsvps by rsvpsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val myRsvp = rsvps.firstOrNull { it.userId == currentUserId }
    val activeAttendees = rsvps.filter { it.status == "GOING" || it.status == "CHECKED_IN" }
    var draft by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("event_room_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(event.title, style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.weight(1f, fill = false))
                    VyoraBadge(label = event.status, color = if (event.status == "LIVE") EmeraldPulse else VipGold)
                }
                Text("${event.category} • ${activeAttendees.size} attending", style = MaterialTheme.typography.bodySmall, color = CyanHighlight)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                VyoraGlassCard(borderColor = ElectricViolet.copy(alpha = 0.5f)) {
                    Text(event.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VyoraPrimaryButton(
                            text = if (myRsvp?.status == "CHECKED_IN") "Checked In" else "Check In Now",
                            icon = Icons.Rounded.EventAvailable,
                            onClick = { onSetRsvp("CHECKED_IN") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("event_checkin_button")
                        )
                        OutlinedButton(
                            onClick = { onSetRsvp(if (myRsvp?.status == "GOING") "LEFT" else "GOING") },
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("event_rsvp_button")
                        ) {
                            Text(if (myRsvp?.status == "GOING") "Leave" else "RSVP")
                        }
                    }
                }
            }

            item {
                VyoraGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Group, contentDescription = null, tint = EmeraldPulse)
                        Text("Attendees (${activeAttendees.size})", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (activeAttendees.isEmpty()) {
                        Text("Be the first to check in or RSVP!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text(
                            activeAttendees.joinToString(" • ") {
                                "${it.displayName}${if (it.status == "CHECKED_IN") " ✓" else ""}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanHighlight
                        )
                    }
                }
            }

            item {
                Text("Live Room Chat", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }

            if (messages.isEmpty()) {
                item {
                    VyoraGlassCard {
                        Text("Say hello to everyone in the event room!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    VyoraGlassCard(
                        borderColor = if (msg.senderId == currentUserId) CyanHighlight.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.1f),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text(msg.senderName, style = MaterialTheme.typography.labelSmall, color = CyanHighlight)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(msg.body, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(600) },
                placeholder = { Text("Message the event room...") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("event_room_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        onSendMessage(draft.trim())
                        draft = ""
                    }
                },
                modifier = Modifier.testTag("event_room_send_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = CyanHighlight)
            }
        }
    }
}
