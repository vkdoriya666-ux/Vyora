package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.UserProfile
import com.example.ui.components.VyoraBadge
import com.example.ui.theme.AmberFlare
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse

internal val QUICK_REACTIONS = listOf("🔥", "💜", "✨", "👍", "😂", "🚀")

@Composable
internal fun CreateGroupDialog(
    friendsProfiles: List<UserProfile>,
    onDismiss: () -> Unit,
    onCreate: (title: String, description: String, memberUids: List<String>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val selectedUids = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Create Group Chat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Group Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = vyoraTextFieldColors()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(300) },
                    label = { Text("Description (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = vyoraTextFieldColors()
                )
                Text("Select Members (${selectedUids.size})", style = MaterialTheme.typography.labelLarge, color = CyanHighlight)
                if (friendsProfiles.isEmpty()) {
                    Text(
                        "Connect with friends first or create the group now and invite members later.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(140.dp)) {
                        items(friendsProfiles, key = { it.userId }) { prof ->
                            val checked = prof.userId in selectedUids
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it) selectedUids.add(prof.userId) else selectedUids.remove(prof.userId)
                                    }
                                )
                                Text("${prof.displayName.ifBlank { prof.handle }} (@${prof.handle})", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.trim().length >= 2,
                onClick = { onCreate(title.trim(), description.trim(), selectedUids.toList()) }
            ) {
                Text("Create", color = CyanHighlight)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun GroupDetailsDialog(
    conversation: Conversation,
    currentUserId: String,
    profiles: List<UserProfile>,
    onUpdateMembers: (updatedMembers: List<String>, newTitle: String?) -> Unit,
    onLeaveGroup: () -> Unit,
    onDismiss: () -> Unit
) {
    val isAdmin = currentUserId in conversation.adminUids
    var groupName by remember(conversation.id) { mutableStateOf(conversation.title) }
    val candidates = profiles.filter { it.userId != currentUserId && it.userId !in conversation.memberUids }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Group Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (conversation.groupDescription.isNotBlank()) {
                    Text(
                        conversation.groupDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isAdmin) {
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it.take(100) },
                        label = { Text("Rename Group") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                }
                Text("Members (${conversation.memberUids.size})", style = MaterialTheme.typography.labelLarge, color = CyanHighlight)
                LazyColumn(modifier = Modifier.height(140.dp)) {
                    items(conversation.memberUids, key = { it }) { uid ->
                        val prof = profiles.firstOrNull { it.userId == uid }
                        val memberIsAdmin = uid in conversation.adminUids
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (uid == currentUserId) "You" else prof?.displayName?.ifBlank { prof.handle } ?: uid.take(8),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (memberIsAdmin) VyoraBadge(label = "ADMIN", color = ElectricViolet)
                            }
                            if (isAdmin && uid != currentUserId) {
                                TextButton(
                                    onClick = {
                                        onUpdateMembers(conversation.memberUids.filter { it != uid }, null)
                                    }
                                ) {
                                    Icon(Icons.Rounded.PersonRemove, contentDescription = "Remove member", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    if (isAdmin && candidates.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Add Explorer", style = MaterialTheme.typography.labelMedium, color = EmeraldPulse)
                        }
                        items(candidates.take(10), key = { "add_${it.userId}" }) { cand ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${cand.displayName.ifBlank { cand.handle }} (@${cand.handle})", style = MaterialTheme.typography.bodySmall)
                                TextButton(
                                    onClick = {
                                        onUpdateMembers(conversation.memberUids + cand.userId, null)
                                    }
                                ) {
                                    Icon(Icons.Rounded.GroupAdd, contentDescription = "Add member", tint = EmeraldPulse)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isAdmin && groupName.trim().length >= 2 && groupName.trim() != conversation.title) {
                    TextButton(
                        onClick = {
                            onUpdateMembers(conversation.memberUids, groupName.trim())
                            onDismiss()
                        }
                    ) { Text("Save Name", color = CyanHighlight) }
                }
                TextButton(
                    onClick = {
                        onLeaveGroup()
                        onDismiss()
                    }
                ) { Text("Leave Group", color = MaterialTheme.colorScheme.error) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
internal fun MessageActionDialog(
    message: ChatMessage,
    isMine: Boolean,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onDeleteForSelf: () -> Unit,
    onDeleteForEveryone: () -> Unit,
    onReport: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Message Options") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    QUICK_REACTIONS.forEach { emoji ->
                        TextButton(onClick = {
                            onReact(emoji)
                            onDismiss()
                        }) {
                            Text(emoji, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
                if (!message.deletedForAll) {
                    TextButton(onClick = { onReply(); onDismiss() }) {
                        Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, tint = CyanHighlight)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reply", color = CyanHighlight)
                    }
                }
                TextButton(onClick = { onDeleteForSelf(); onDismiss() }) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete for me")
                }
                if (isMine && !message.deletedForAll) {
                    TextButton(onClick = { onDeleteForEveryone(); onDismiss() }) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete for everyone", color = MaterialTheme.colorScheme.error)
                    }
                }
                if (!isMine) {
                    TextButton(onClick = { onReport(); onDismiss() }) {
                        Icon(Icons.Rounded.Flag, contentDescription = null, tint = AmberFlare)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Report message", color = AmberFlare)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
