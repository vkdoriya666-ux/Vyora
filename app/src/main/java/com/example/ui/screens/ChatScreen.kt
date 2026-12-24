package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.layout.ContentScale
import com.example.core.UiState
import com.example.core.VoiceNoteHelper
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.Friendship
import com.example.data.model.MediaAsset
import com.example.data.model.UserBlock
import com.example.data.model.UserPresence
import com.example.data.model.UserProfile
import com.example.ui.components.SyncedMediaImage
import com.example.ui.components.SyncedVoiceNotePlayer
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraEmptyState
import com.example.ui.components.VyoraErrorState
import com.example.ui.components.VyoraFilterPanel
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraIconButton
import com.example.ui.components.VyoraLoadingState
import com.example.ui.components.VyoraSearchBar
import com.example.ui.theme.AmberFlare
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.VipGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import java.io.File

private enum class ChatTab(val label: String) {
    CHATS("Conversations"),
    FRIENDS("Friends & Requests"),
    BLOCKED("Blocked")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(
    currentUserId: String,
    currentUserName: String = "Explorer",
    conversationsState: UiState<List<Conversation>>,
    friendshipsState: UiState<List<Friendship>>,
    publicProfilesState: UiState<List<UserProfile>>,
    blocksState: UiState<List<UserBlock>> = UiState.Success(emptyList()),
    presenceState: UiState<List<UserPresence>> = UiState.Success(emptyList()),
    sharePresenceEnabled: Boolean = true,
    onToggleSharePresence: (Boolean) -> Unit = {},
    observeMessages: (conversationId: String) -> Flow<List<ChatMessage>>,
    fetchMediaAsset: suspend (String) -> MediaAsset? = { null },
    onUploadImage: (Uri, (String) -> Unit) -> Unit = { _, onDone -> onDone("") },
    onUploadVoice: (filePath: String, durationMs: Long, onUploaded: (String) -> Unit) -> Unit = { _, _, onDone -> onDone("") },
    onAcceptFriend: (Friendship) -> Unit,
    onRemoveOrCancelFriend: (friendshipId: String, message: String) -> Unit = { _, _ -> },
    onAddFriend: (recipientId: String) -> Unit,
    onBlockUser: (blockedUid: String, label: String) -> Unit = { _, _ -> },
    onUnblockUser: (blockedUid: String, label: String) -> Unit = { _, _ -> },
    onCreateConversation: (title: String, otherUid: String, onCreated: (String) -> Unit) -> Unit,
    onCreateGroup: (title: String, description: String, memberUids: List<String>, onCreated: (String) -> Unit) -> Unit = { _, _, _, _ -> },
    onUpdateGroupMembers: (Conversation, List<String>, String?) -> Unit = { _, _, _ -> },
    onLeaveGroup: (Conversation, () -> Unit) -> Unit = { _, _ -> },
    onSendMessage: (
        conversation: Conversation,
        body: String,
        messageType: String,
        mediaDurationMs: Long,
        mediaAssetId: String,
        replyTo: ChatMessage?
    ) -> Unit,
    onSetTyping: (conversationId: String, typing: Boolean) -> Unit = { _, _ -> },
    onMarkRead: (conversationId: String, messages: List<ChatMessage>) -> Unit = { _, _ -> },
    onToggleReaction: (conversationId: String, message: ChatMessage, emoji: String) -> Unit = { _, _, _ -> },
    onDeleteForSelf: (conversationId: String, messageId: String) -> Unit = { _, _ -> },
    onDeleteForEveryone: (conversationId: String, messageId: String) -> Unit = { _, _ -> },
    onReport: (targetType: String, targetId: String, reason: String) -> Unit = { _, _, _ -> },
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val voiceHelper = remember(context) { VoiceNoteHelper(context) }
    DisposableEffect(voiceHelper) {
        onDispose { voiceHelper.releaseAll() }
    }

    var activeConversationId by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableStateOf(ChatTab.CHATS) }
    var messageText by remember { mutableStateOf("") }
    var threadSearchOpen by remember { mutableStateOf(false) }
    var threadQuery by remember { mutableStateOf("") }
    var listQuery by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var actionTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var showCreateGroup by remember { mutableStateOf(false) }
    var showGroupDetails by remember { mutableStateOf(false) }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }

    var isRecording by remember { mutableStateOf(false) }
    var recordedVoiceFile by remember { mutableStateOf<File?>(null) }
    var recordedDurationMs by remember { mutableLongStateOf(0L) }
    var isPlayingVoice by remember { mutableStateOf(false) }
    var micNotice by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceHelper.startRecording().onSuccess {
                isRecording = true
                micNotice = null
            }.onFailure { err ->
                micNotice = err.localizedMessage ?: "Unable to access microphone."
            }
        } else {
            micNotice = "Microphone permission is required to record voice notes."
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) pickedImageUri = uri }

    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val friendships = (friendshipsState as? UiState.Success)?.data.orEmpty()
    val profiles = (publicProfilesState as? UiState.Success)?.data.orEmpty()
    val blocks = (blocksState as? UiState.Success)?.data.orEmpty()
    val blockedIds = remember(blocks) { blocks.map { it.blockedId }.toSet() }
    val presences = (presenceState as? UiState.Success)?.data.orEmpty()
    val onlineIds = remember(presences) { presences.filter { it.online && it.showPresence }.map { it.userId }.toSet() }
    val activeConversation = conversations.firstOrNull { it.id == activeConversationId }

    BackHandler {
        if (activeConversationId != null) {
            activeConversationId = null
            replyTarget = null
            threadSearchOpen = false
            threadQuery = ""
        } else {
            onBack()
        }
    }

    // Active Chat Thread
    if (activeConversation != null) {
        val rawMessages by remember(activeConversation.id) {
            observeMessages(activeConversation.id)
        }.collectAsStateWithLifecycle(initialValue = emptyList())

        val visibleMessages = remember(rawMessages, threadQuery, currentUserId) {
            rawMessages
                .filter { currentUserId !in it.deletedForUids }
                .filter { threadQuery.isBlank() || it.body.contains(threadQuery, ignoreCase = true) }
        }

        // Real read receipts
        LaunchedEffect(rawMessages.size, activeConversation.id) {
            if (rawMessages.isNotEmpty()) onMarkRead(activeConversation.id, rawMessages)
        }

        // Real typing indicator debounce
        LaunchedEffect(messageText, activeConversation.id) {
            if (messageText.isNotEmpty()) {
                onSetTyping(activeConversation.id, true)
                delay(2000L)
                onSetTyping(activeConversation.id, false)
            } else {
                onSetTyping(activeConversation.id, false)
            }
        }

        val othersTyping = activeConversation.typingUids.filter { it != currentUserId }
        val otherDirectUid = if (activeConversation.type == "DIRECT") {
            activeConversation.memberUids.firstOrNull { it != currentUserId }
        } else null
        val otherOnline = otherDirectUid != null && otherDirectUid in onlineIds
        val quickEmojis = listOf("✨", "🚀", "🌌", "🔥", "💜", "👋", "🎯", "🤝")

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        activeConversationId = null
                        replyTarget = null
                        threadSearchOpen = false
                    },
                    modifier = Modifier.testTag("chat_thread_back")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to chats")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(activeConversation.title.ifBlank { "VYORA Chat" }, style = MaterialTheme.typography.titleLarge)
                        if (otherOnline) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPulse)
                            )
                        }
                    }
                    Text(
                        when {
                            othersTyping.isNotEmpty() -> "Typing..."
                            activeConversation.type == "GROUP" -> "${activeConversation.memberUids.size} members • Group"
                            otherOnline -> "Online • Live"
                            else -> "${activeConversation.memberUids.size} members"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (othersTyping.isNotEmpty() || otherOnline) EmeraldPulse else CyanHighlight
                    )
                }
                IconButton(onClick = { threadSearchOpen = !threadSearchOpen }) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search messages", tint = CyanHighlight)
                }
                if (activeConversation.type == "GROUP") {
                    IconButton(onClick = { showGroupDetails = true }) {
                        Icon(Icons.Rounded.Info, contentDescription = "Group details", tint = ElectricViolet)
                    }
                }
            }

            if (threadSearchOpen) {
                VyoraSearchBar(
                    query = threadQuery,
                    onQueryChange = { threadQuery = it },
                    placeholder = "Search messages in thread...",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (visibleMessages.isEmpty()) {
                    item {
                        VyoraEmptyState(
                            title = if (threadQuery.isBlank()) "Start the Signal" else "No Matches",
                            subtitle = "Messages sync securely in real time. Tap any message for reactions, reply, or delete.",
                            icon = Icons.Rounded.ChatBubbleOutline
                        )
                    }
                } else {
                    items(visibleMessages, key = { it.id }) { msg ->
                        val isMine = msg.senderId == currentUserId
                        val readByOthers = msg.readByUids.any { it != msg.senderId }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (isMine) 18.dp else 4.dp,
                                    bottomEnd = if (isMine) 4.dp else 18.dp
                                ),
                                color = if (msg.deletedForAll) {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                } else if (isMine) {
                                    ElectricViolet.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .widthIn(max = 285.dp)
                                    .clickable { actionTarget = msg }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    if (activeConversation.type == "GROUP" && !isMine && !msg.deletedForAll) {
                                        val sender = profiles.firstOrNull { it.userId == msg.senderId }
                                        Text(
                                            sender?.displayName?.ifBlank { sender.handle } ?: msg.senderId.take(6),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanHighlight
                                        )
                                    }
                                    if (msg.replyPreview.isNotBlank() && !msg.deletedForAll) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color.Black.copy(alpha = 0.25f),
                                            modifier = Modifier.padding(bottom = 4.dp)
                                        ) {
                                            Text(
                                                "↪ ${msg.replyPreview}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CyanHighlight,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    if (!msg.deletedForAll && msg.messageType == "IMAGE" && msg.mediaAssetId.isNotBlank()) {
                                        SyncedMediaImage(
                                            assetId = msg.mediaAssetId,
                                            fetchAsset = fetchMediaAsset,
                                            contentDescription = "Shared chat photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(170.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .padding(bottom = 6.dp)
                                        )
                                    } else if (!msg.deletedForAll && msg.messageType == "VOICE" && msg.mediaAssetId.isNotBlank()) {
                                        SyncedVoiceNotePlayer(
                                            assetId = msg.mediaAssetId,
                                            durationMs = msg.mediaDurationMs,
                                            fetchAsset = fetchMediaAsset,
                                            modifier = Modifier.padding(bottom = 4.dp)
                                        )
                                    }
                                    val prefix = when {
                                        msg.deletedForAll -> ""
                                        msg.messageType == "VOICE" && msg.mediaAssetId.isBlank() -> "🎤 Voice note (${VoiceNoteHelper.formatDuration(msg.mediaDurationMs)}) • "
                                        msg.messageType == "IMAGE" && msg.mediaAssetId.isBlank() -> "🖼 Image • "
                                        else -> ""
                                    }
                                    if (msg.deletedForAll || (msg.messageType == "TEXT") || msg.mediaAssetId.isBlank() || (msg.body.isNotBlank() && msg.body != "Photo" && msg.body != "Voice note")) {
                                        Text(
                                            text = if (msg.deletedForAll) "Message deleted" else "$prefix${msg.body}",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontStyle = if (msg.deletedForAll) FontStyle.Italic else FontStyle.Normal
                                            ),
                                            color = if (msg.deletedForAll) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else if (isMine) {
                                                Color.White
                                            } else {
                                                MaterialTheme.colorScheme.onBackground
                                            }
                                        )
                                    }
                                }
                            }
                            if (msg.reactions.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.padding(top = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    msg.reactions.forEach { (emoji, uids) ->
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            onClick = { onToggleReaction(activeConversation.id, msg, emoji) }
                                        ) {
                                            Text(
                                                "$emoji ${uids.size}",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = formatSocialTime(msg.createdAt) + if (isMine) {
                                    if (readByOthers) " • Read" else " • Sent"
                                } else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (micNotice != null) {
                Text(
                    micNotice!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberFlare,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // Local voice recording preview bar
            recordedVoiceFile?.let { file ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CyanHighlight.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(
                                onClick = {
                                    if (isPlayingVoice) {
                                        voiceHelper.stopPlayback()
                                        isPlayingVoice = false
                                    } else {
                                        isPlayingVoice = true
                                        voiceHelper.play(file) { isPlayingVoice = false }
                                    }
                                }
                            ) {
                                Icon(
                                    if (isPlayingVoice) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play voice preview",
                                    tint = CyanHighlight
                                )
                            }
                            Text(
                                "Voice note ${VoiceNoteHelper.formatDuration(recordedDurationMs)} ready to send",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanHighlight
                            )
                        }
                        Row {
                            TextButton(
                                onClick = {
                                    val dur = recordedDurationMs
                                    val reply = replyTarget
                                    val path = file.absolutePath
                                    voiceHelper.stopPlayback()
                                    onUploadVoice(path, dur) { assetId ->
                                        onSendMessage(
                                            activeConversation,
                                            "Voice note",
                                            "VOICE",
                                            dur,
                                            assetId,
                                            reply
                                        )
                                    }
                                    recordedVoiceFile = null
                                    recordedDurationMs = 0L
                                    replyTarget = null
                                }
                            ) { Text("Send", color = EmeraldPulse) }
                            IconButton(onClick = { recordedVoiceFile = null; voiceHelper.stopPlayback() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Discard recording")
                            }
                        }
                    }
                }
            }

            // Picked image ready to send
            if (pickedImageUri != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CyanHighlight.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Photo ready (${pickedImageUri?.lastPathSegment ?: "image"})",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanHighlight,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                val uri = pickedImageUri
                                val reply = replyTarget
                                val caption = messageText.trim().ifEmpty { "Photo" }
                                if (uri != null) {
                                    onUploadImage(uri) { assetId ->
                                        onSendMessage(
                                            activeConversation,
                                            caption,
                                            "IMAGE",
                                            0L,
                                            assetId,
                                            reply
                                        )
                                    }
                                }
                                pickedImageUri = null
                                messageText = ""
                                replyTarget = null
                            }
                        ) { Text("Send", color = EmeraldPulse) }
                        IconButton(onClick = { pickedImageUri = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear image")
                        }
                    }
                }
            }

            if (replyTarget != null) {
                Surface(
                    color = ElectricViolet.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Replying: ${replyTarget?.body?.take(50)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanHighlight,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { replyTarget = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel reply")
                        }
                    }
                }
            }

            // Quick Emoji Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                quickEmojis.forEach { emoji ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        onClick = { messageText += emoji }
                    ) {
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Text(emoji, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            // Composer with Image Picker & Real MediaRecorder Voice Note
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("chat_image_picker_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = "Pick image", tint = CyanHighlight)
                }
                IconButton(
                    onClick = {
                        if (isRecording) {
                            val (file, dur) = voiceHelper.stopRecording()
                            isRecording = false
                            recordedVoiceFile = file
                            recordedDurationMs = dur
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                voiceHelper.startRecording().onSuccess {
                                    isRecording = true
                                    micNotice = null
                                }.onFailure {
                                    micNotice = it.localizedMessage ?: "Microphone unavailable."
                                }
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isRecording) MaterialTheme.colorScheme.error else Color.Transparent)
                        .testTag("chat_voice_record_button")
                ) {
                    Icon(
                        if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isRecording) "Stop recording" else "Record voice note",
                        tint = if (isRecording) Color.White else ElectricViolet
                    )
                }
                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it.take(1500) },
                    placeholder = { Text(if (isRecording) "Recording audio..." else "Message...") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                    colors = vyoraTextFieldColors()
                )
                IconButton(
                    onClick = {
                        val trimmed = messageText.trim()
                        if (trimmed.isNotEmpty()) {
                            onSendMessage(activeConversation, trimmed, "TEXT", 0L, "", replyTarget)
                            messageText = ""
                            replyTarget = null
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ElectricViolet)
                        .testTag("chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color.White)
                }
            }
        }

        actionTarget?.let { msg ->
            MessageActionDialog(
                message = msg,
                isMine = msg.senderId == currentUserId,
                onReact = { emoji -> onToggleReaction(activeConversation.id, msg, emoji) },
                onReply = { replyTarget = msg },
                onDeleteForSelf = { onDeleteForSelf(activeConversation.id, msg.id) },
                onDeleteForEveryone = { onDeleteForEveryone(activeConversation.id, msg.id) },
                onReport = { onReport("message", msg.id, "Reported chat message") },
                onDismiss = { actionTarget = null }
            )
        }

        if (showGroupDetails) {
            GroupDetailsDialog(
                conversation = activeConversation,
                currentUserId = currentUserId,
                profiles = profiles,
                onUpdateMembers = { members, newTitle ->
                    onUpdateGroupMembers(activeConversation, members, newTitle)
                },
                onLeaveGroup = {
                    onLeaveGroup(activeConversation) { activeConversationId = null }
                },
                onDismiss = { showGroupDetails = false }
            )
        }
        return
    }

    // Main Chat / Friends / Blocked view
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("VYORA Chat", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            "Direct messages, group squads & real presence",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                VyoraIconButton(
                    icon = Icons.Rounded.GroupAdd,
                    contentDescription = "Create group chat",
                    tint = CyanHighlight,
                    onClick = { showCreateGroup = true },
                    modifier = Modifier.testTag("chat_create_group_button")
                )
            }
        }

        item {
            VyoraFilterPanel(
                options = ChatTab.entries,
                selected = selectedTab,
                labelOf = { it.label },
                onSelect = { selectedTab = it }
            )
        }

        item {
            VyoraSearchBar(
                query = listQuery,
                onQueryChange = { listQuery = it },
                placeholder = when (selectedTab) {
                    ChatTab.CHATS -> "Search conversations..."
                    ChatTab.FRIENDS -> "Search friends & explorers..."
                    ChatTab.BLOCKED -> "Search blocked users..."
                }
            )
        }

        when (selectedTab) {
            ChatTab.CHATS -> {
                when (conversationsState) {
                    is UiState.Loading -> item { VyoraLoadingState("Loading conversations...") }
                    is UiState.Error -> item { VyoraErrorState(conversationsState.message) }
                    is UiState.Success -> {
                        val filtered = conversations.filter {
                            listQuery.isBlank() || it.title.contains(listQuery, ignoreCase = true) ||
                                it.lastMessage.contains(listQuery, ignoreCase = true)
                        }
                        if (filtered.isEmpty()) {
                            item {
                                VyoraEmptyState(
                                    title = "No Conversations Yet",
                                    subtitle = "Open Friends & Requests to message an explorer or tap the Group icon to create a squad.",
                                    icon = Icons.Rounded.ChatBubbleOutline
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { convo ->
                                val otherUid = if (convo.type == "DIRECT") convo.memberUids.firstOrNull { it != currentUserId } else null
                                val online = otherUid != null && otherUid in onlineIds
                                val othersTyping = convo.typingUids.any { it != currentUserId }
                                val unreadIndicator = convo.lastSenderId.isNotBlank() && convo.lastSenderId != currentUserId
                                VyoraGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { activeConversationId = convo.id },
                                    borderColor = (if (convo.type == "GROUP") ElectricViolet else ElectricBlue).copy(alpha = 0.45f)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Box {
                                                Box(
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            (if (convo.type == "GROUP") ElectricViolet else ElectricBlue).copy(alpha = 0.22f)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        if (convo.type == "GROUP") Icons.Rounded.Group else Icons.Rounded.ChatBubbleOutline,
                                                        contentDescription = null,
                                                        tint = CyanHighlight
                                                    )
                                                }
                                                if (online) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clip(CircleShape)
                                                            .background(EmeraldPulse)
                                                            .align(Alignment.BottomEnd)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(convo.title.ifBlank { "Squad Channel" }, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    if (othersTyping) "Typing..." else convo.lastMessage.ifBlank { "Tap to open thread" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (othersTyping) EmeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            VyoraBadge(
                                                label = if (convo.type == "GROUP") "GROUP" else "DIRECT",
                                                color = if (convo.type == "GROUP") ElectricViolet else CyanHighlight
                                            )
                                            if (unreadIndicator) {
                                                VyoraBadge(label = "NEW", color = EmeraldPulse)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ChatTab.FRIENDS -> {
                item {
                    VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Share Online Presence", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Uses real app lifecycle status. Hidden when toggled off.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = sharePresenceEnabled,
                                onCheckedChange = onToggleSharePresence
                            )
                        }
                    }
                }

                val pendingIncoming = friendships.filter { it.status == "PENDING" && it.recipientId == currentUserId }
                val pendingOutgoing = friendships.filter { it.status == "PENDING" && it.requesterId == currentUserId }
                val accepted = friendships.filter { it.status == "ACCEPTED" }
                val connectedIds = friendships.flatMap { it.memberUids }.toSet()
                val suggestions = profiles.filter {
                    it.userId != currentUserId &&
                        it.userId !in connectedIds &&
                        it.userId !in blockedIds &&
                        it.discoveryEnabled &&
                        (listQuery.isBlank() ||
                            it.displayName.contains(listQuery, ignoreCase = true) ||
                            it.handle.contains(listQuery, ignoreCase = true))
                }

                if (pendingIncoming.isNotEmpty()) {
                    item { Text("Incoming Requests (${pendingIncoming.size})", style = MaterialTheme.typography.titleMedium) }
                    items(pendingIncoming, key = { it.id }) { fr ->
                        val other = profiles.firstOrNull { it.userId == fr.requesterId }
                        VyoraGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = VipGold.copy(alpha = 0.5f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(other?.displayName?.ifBlank { other.handle } ?: "Explorer", style = MaterialTheme.typography.titleMedium)
                                    Text("@${other?.handle ?: fr.requesterId.take(6)}", style = MaterialTheme.typography.bodySmall, color = CyanHighlight)
                                }
                                Row {
                                    TextButton(onClick = { onAcceptFriend(fr) }) {
                                        Text("Accept", color = EmeraldPulse)
                                    }
                                    TextButton(onClick = { onRemoveOrCancelFriend(fr.id, "Request rejected.") }) {
                                        Text("Reject", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                if (pendingOutgoing.isNotEmpty()) {
                    item { Text("Outgoing Requests (${pendingOutgoing.size})", style = MaterialTheme.typography.titleMedium) }
                    items(pendingOutgoing, key = { it.id }) { fr ->
                        val other = profiles.firstOrNull { it.userId == fr.recipientId }
                        VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(other?.displayName?.ifBlank { other.handle } ?: "Explorer", style = MaterialTheme.typography.titleMedium)
                                    Text("Pending response", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { onRemoveOrCancelFriend(fr.id, "Request cancelled.") }) {
                                    Text("Cancel", color = AmberFlare)
                                }
                            }
                        }
                    }
                }

                if (accepted.isNotEmpty()) {
                    item { Text("Connected Friends (${accepted.size})", style = MaterialTheme.typography.titleMedium) }
                    items(accepted, key = { it.id }) { fr ->
                        val otherUid = if (fr.requesterId == currentUserId) fr.recipientId else fr.requesterId
                        val other = profiles.firstOrNull { it.userId == otherUid }
                        val label = other?.displayName?.ifBlank { other.handle } ?: "Explorer ${otherUid.take(6)}"
                        val isOnline = otherUid in onlineIds
                        VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box {
                                        Icon(Icons.Rounded.Person, contentDescription = null, tint = if (isOnline) EmeraldPulse else CyanHighlight)
                                        if (isOnline) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(EmeraldPulse)
                                                    .align(Alignment.BottomEnd)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(label, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            if (isOnline) "Online now" else "Offline • Tap chat",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isOnline) EmeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row {
                                    VyoraIconButton(
                                        icon = Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = "Start chat",
                                        tint = CyanHighlight,
                                        onClick = {
                                            onCreateConversation(label, otherUid) { newId ->
                                                activeConversationId = newId
                                            }
                                        }
                                    )
                                    VyoraIconButton(
                                        icon = Icons.Rounded.Block,
                                        contentDescription = "Block user",
                                        tint = MaterialTheme.colorScheme.error,
                                        onClick = { onBlockUser(otherUid, label) }
                                    )
                                    TextButton(onClick = { onRemoveOrCancelFriend(fr.id, "Friend removed.") }) {
                                        Text("Remove", color = AmberFlare)
                                    }
                                }
                            }
                        }
                    }
                }

                item { Text("Discover Explorers", style = MaterialTheme.typography.titleMedium) }
                if (suggestions.isEmpty()) {
                    item {
                        VyoraEmptyState(
                            title = "No New Explorers",
                            subtitle = "Online presence counts are never fabricated. Other registered players appear here automatically.",
                            icon = Icons.Rounded.Group
                        )
                    }
                } else {
                    items(suggestions, key = { it.userId.ifBlank { it.id } }) { prof ->
                        VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prof.displayName.ifBlank { prof.handle }, style = MaterialTheme.typography.titleMedium)
                                    Text("@${prof.handle} • ${prof.archetype}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row {
                                    VyoraIconButton(
                                        icon = Icons.Rounded.PersonAdd,
                                        contentDescription = "Add friend",
                                        tint = CyanHighlight,
                                        onClick = { onAddFriend(prof.userId) }
                                    )
                                    VyoraIconButton(
                                        icon = Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = "Message",
                                        tint = ElectricViolet,
                                        onClick = {
                                            onCreateConversation(prof.displayName.ifBlank { prof.handle }, prof.userId) { id ->
                                                activeConversationId = id
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ChatTab.BLOCKED -> {
                if (blocks.isEmpty()) {
                    item {
                        VyoraEmptyState(
                            title = "No Blocked Users",
                            subtitle = "Blocked accounts cannot send you friend requests or open new direct chats.",
                            icon = Icons.Rounded.Block
                        )
                    }
                } else {
                    items(blocks, key = { it.id }) { block ->
                        val prof = profiles.firstOrNull { it.userId == block.blockedId }
                        val label = prof?.displayName?.ifBlank { prof.handle } ?: block.blockedId.take(8)
                        VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = { onUnblockUser(block.blockedId, label) }) {
                                    Text("Unblock", color = CyanHighlight)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateGroup) {
        val friendUids = friendships.filter { it.status == "ACCEPTED" }.flatMap { it.memberUids }.filter { it != currentUserId }.toSet()
        val friendProfiles = profiles.filter { it.userId in friendUids }
        CreateGroupDialog(
            friendsProfiles = friendProfiles,
            onDismiss = { showCreateGroup = false },
            onCreate = { title, desc, members ->
                onCreateGroup(title, desc, members) { newId ->
                    showCreateGroup = false
                    activeConversationId = newId
                }
            }
        )
    }
}
