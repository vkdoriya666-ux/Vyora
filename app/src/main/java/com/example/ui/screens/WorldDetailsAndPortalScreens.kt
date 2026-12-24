package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LiveEvent
import com.example.data.model.MysteryCase
import com.example.data.model.UniversePortalItem
import com.example.data.model.UniverseZone
import com.example.data.model.UserProfile
import com.example.data.model.VirtualWorld
import com.example.data.model.WorldAccessRequest
import com.example.data.model.WorldParticipant
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraPrimaryButton
import com.example.ui.components.VyoraStatTile
import com.example.ui.theme.AmberFlare
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.VipGold
import com.example.viewmodel.ActiveWorldSession
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

@Composable
fun WorldDetailsScreen(
    portal: UniversePortalItem,
    currentUserId: String,
    currentUserName: String,
    isFavorite: Boolean,
    myAccessRequests: List<WorldAccessRequest>,
    participantsFlow: Flow<List<WorldParticipant>>,
    isBusy: Boolean,
    onToggleFavorite: (worldId: String, worldTitle: String, category: String, isVirtualWorldDoc: Boolean) -> Unit,
    onEnterWorld: () -> Unit,
    onOpenMystery: ((MysteryCase) -> Unit)? = null,
    onOpenEventRoom: ((LiveEvent) -> Unit)? = null,
    onRequestAccess: (VirtualWorld, String) -> Unit,
    onUpdateWorldSettings: (worldId: String, title: String, description: String, rules: String, visibility: String, category: String) -> Unit,
    onReport: (targetType: String, targetId: String, reason: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val participants by participantsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val sourceWorld = portal.sourceWorld
    val worldId = sourceWorld?.id ?: portal.id
    val isOwner = portal.creatorId.isNotBlank() && portal.creatorId == currentUserId
    val isRestricted = sourceWorld != null && portal.visibility != "PUBLIC" && !isOwner
    val existingReq = myAccessRequests.firstOrNull { it.worldId == worldId }
    val approvedAccess = existingReq?.status == "APPROVED"

    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("") }
    var showRequestDialog by remember { mutableStateOf(false) }
    var requestNote by remember { mutableStateOf("") }
    var showEditDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cover Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
            ) {
                Image(
                    painter = painterResource(id = drawableForZone(portal.zone)),
                    contentDescription = portal.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(MidnightVoid.copy(alpha = 0.45f), MidnightVoid.copy(alpha = 0.25f), MidnightVoid)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianSurface.copy(alpha = 0.72f))
                            .testTag("world_details_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = {
                                onToggleFavorite(worldId, portal.title, portal.zone.id, sourceWorld != null)
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ObsidianSurface.copy(alpha = 0.72f))
                                .testTag("world_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                                tint = if (isFavorite) Color(0xFFF472B6) else Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Check out '${portal.title}' in VYORA (${portal.zone.title}): ${portal.description.take(120)}"
                                    )
                                }
                                context.startActivity(Intent.createChooser(send, "Share World Portal"))
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ObsidianSurface.copy(alpha = 0.72f))
                                .testTag("world_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share world", tint = CyanHighlight)
                        }
                        IconButton(
                            onClick = { showReportDialog = true },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ObsidianSurface.copy(alpha = 0.72f))
                                .testTag("world_report_button")
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = "Report world", tint = AmberFlare)
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VyoraBadge(label = portal.zone.title, color = portal.zone.accentColor)
                        VyoraBadge(label = portal.visibility.replace('_', ' '), color = if (portal.visibility == "PUBLIC") EmeraldPulse else VipGold)
                        if (portal.featured) VyoraBadge(label = "FEATURED", color = VipGold)
                    }
                    Text(portal.title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text("by ${portal.creatorLabel} • ${portal.ageRating} Rating", style = MaterialTheme.typography.bodySmall, color = CyanHighlight)
                }
            }
        }

        // Honest live Firestore stats
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VyoraStatTile("Active", "${participants.size}", EmeraldPulse, Modifier.weight(1f))
                VyoraStatTile("Visits", "${portal.visitCount}", ElectricBlue, Modifier.weight(1f))
                VyoraStatTile("Favorites", "${portal.favoriteCount}", ElectricViolet, Modifier.weight(1f))
            }
        }

        // Primary CTA (Enter World / Request Access / Pending)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isRestricted || approvedAccess) {
                    VyoraPrimaryButton(
                        text = if (portal.portalKind == "EVENT") "Enter Event Portal" else "Enter World Portal",
                        onClick = onEnterWorld,
                        loading = isBusy,
                        icon = Icons.Rounded.PlayArrow,
                        modifier = Modifier.testTag("world_enter_button")
                    )
                } else {
                    when (existingReq?.status) {
                        "PENDING" -> VyoraGlassCard(borderColor = VipGold.copy(alpha = 0.6f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = VipGold)
                                Text("Entry request is pending owner approval.", color = VipGold, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        else -> VyoraPrimaryButton(
                            text = "Request Access (${portal.visibility.replace('_', ' ')})",
                            onClick = { showRequestDialog = true },
                            loading = isBusy,
                            icon = Icons.Rounded.Lock,
                            modifier = Modifier.testTag("world_request_access_button")
                        )
                    }
                }
                if (isOwner && sourceWorld != null) {
                    OutlinedButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("world_edit_settings_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit World Settings & Permissions")
                    }
                }
            }
        }

        // Description
        item {
            VyoraGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Text("About this Portal", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    portal.description.ifBlank { portal.subtitle.ifBlank { "Explore this portal inside the VYORA Living Universe." } },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Rules & Access Info
        item {
            VyoraGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Text("Rules & Access", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    portal.rules.ifBlank { "Follow VYORA Community Safety guidelines: respect all explorers and creators." },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VyoraBadge(label = "Category: ${portal.zone.title}", color = ElectricBlue)
                    VyoraBadge(label = "Status: ${portal.status}", color = EmeraldPulse)
                }
            }
        }

        if (portal.sourceMystery != null && onOpenMystery != null) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    VyoraPrimaryButton(
                        text = "Investigate Mystery Case",
                        icon = Icons.Rounded.Psychology,
                        onClick = { onOpenMystery(portal.sourceMystery) },
                        modifier = Modifier.testTag("world_details_investigate_mystery")
                    )
                }
            }
        }

        if (portal.sourceEvent != null && onOpenEventRoom != null) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    VyoraPrimaryButton(
                        text = "Enter Live Event Room",
                        icon = Icons.Rounded.Group,
                        onClick = { onOpenEventRoom(portal.sourceEvent) },
                        modifier = Modifier.testTag("world_details_enter_event_room")
                    )
                }
            }
        }

        // Real-time Active Participants list
        item {
            VyoraGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Group, contentDescription = null, tint = EmeraldPulse)
                    Text("Active Participants (${participants.size})", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (participants.isEmpty()) {
                    Text(
                        "No explorers are currently inside this portal. Be the first to enter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    participants.take(12).forEach { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPulse)
                            )
                            Text(p.displayName.ifBlank { "Explorer" }, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Report World Portal") },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it },
                    label = { Text("Reason (safety, spam, inappropriate...)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (reportReason.isNotBlank()) {
                            onReport("world", worldId, reportReason.trim())
                            reportReason = ""
                            showReportDialog = false
                        }
                    }
                ) { Text("Submit Report", color = AmberFlare) }
            },
            dismissButton = { TextButton(onClick = { showReportDialog = false }) { Text("Cancel") } }
        )
    }

    if (showRequestDialog && sourceWorld != null) {
        AlertDialog(
            onDismissRequest = { showRequestDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Request Portal Entry") },
            text = {
                OutlinedTextField(
                    value = requestNote,
                    onValueChange = { requestNote = it },
                    label = { Text("Optional message to owner") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRequestAccess(sourceWorld, requestNote.trim())
                        showRequestDialog = false
                        requestNote = ""
                    }
                ) { Text("Send Request", color = CyanHighlight) }
            },
            dismissButton = { TextButton(onClick = { showRequestDialog = false }) { Text("Cancel") } }
        )
    }

    if (showEditDialog && sourceWorld != null) {
        var title by remember { mutableStateOf(sourceWorld.title) }
        var desc by remember { mutableStateOf(sourceWorld.description) }
        var rules by remember { mutableStateOf(sourceWorld.rules) }
        var vis by remember { mutableStateOf(sourceWorld.visibility) }
        var cat by remember { mutableStateOf(sourceWorld.category) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("World Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rules, onValueChange = { rules = it }, label = { Text("Rules") }, modifier = Modifier.fillMaxWidth())
                    Text("Visibility", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("PUBLIC", "FRIENDS_ONLY", "PRIVATE").forEach { v ->
                            FilterChip(selected = vis == v, onClick = { vis = v }, label = { Text(v.replace('_', ' ')) })
                        }
                    }
                    Text("Zone", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        UniverseZone.entries.forEach { z ->
                            FilterChip(selected = cat == z.id, onClick = { cat = z.id }, label = { Text(z.title) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateWorldSettings(sourceWorld.id, title.trim(), desc.trim(), rules.trim(), vis, cat)
                        showEditDialog = false
                    }
                ) { Text("Save", color = CyanHighlight) }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun PortalEntryScreen(
    portal: UniversePortalItem,
    session: ActiveWorldSession,
    participantsFlow: Flow<List<WorldParticipant>>,
    friends: List<UserProfile>,
    currentUserName: String,
    onInviteFriend: (friendUid: String, worldTitle: String) -> Unit,
    onEnterLiveWorld: (() -> Unit)? = null,
    onPlayMiniGame: (() -> Unit)? = null,
    onExitWorld: () -> Unit
) {
    BackHandler(onBack = onExitWorld)
    val participants by participantsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var elapsedSec by remember(session.enteredAtMs) {
        mutableLongStateOf(((System.currentTimeMillis() - session.enteredAtMs) / 1000L).coerceAtLeast(0L))
    }
    var showInviteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(session.enteredAtMs) {
        while (true) {
            delay(1000L)
            elapsedSec = ((System.currentTimeMillis() - session.enteredAtMs) / 1000L).coerceAtLeast(0L)
        }
    }

    val mins = elapsedSec / 60L
    val secs = elapsedSec % 60L
    val timerText = "%02d:%02d".format(mins, secs)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    VyoraBadge(label = "ACTIVE PORTAL SESSION", color = EmeraldPulse)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(portal.title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurface)
                        .border(1.dp, CyanHighlight.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = "Session timer", tint = CyanHighlight, modifier = Modifier.size(16.dp))
                    Text(timerText, style = MaterialTheme.typography.labelLarge, color = CyanHighlight)
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, portal.zone.accentColor.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = drawableForZone(portal.zone)),
                    contentDescription = portal.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, MidnightVoid.copy(alpha = 0.85f))))
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Text(portal.zone.title, style = MaterialTheme.typography.labelMedium, color = portal.zone.accentColor)
                    Text(
                        portal.subtitle.ifBlank { "Live Portal Presence" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
            }
        }

        item {
            VyoraGlassCard(borderColor = ElectricBlue.copy(alpha = 0.45f)) {
                Text("Live Presence Active", style = MaterialTheme.typography.titleSmall, color = CyanHighlight)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Your visit and active explorer list sync in real time. " +
                        "Step into the live 2.5D multiplayer space to move around, send emotes, and see other explorers live.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            VyoraGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = EmeraldPulse)
                        Text("Explorers Inside (${participants.size})", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    TextButton(
                        onClick = { showInviteDialog = true },
                        modifier = Modifier.testTag("portal_invite_friend_button")
                    ) {
                        Text("Invite Friend", color = VipGold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (participants.isEmpty()) {
                    Text("Syncing active explorer list...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    participants.forEach { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(EmeraldPulse))
                            Text(p.displayName.ifBlank { "Explorer" }, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                    }
                }
            }
        }

        if (portal.rules.isNotBlank()) {
            item {
                VyoraGlassCard {
                    Text("World Rules", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(portal.rules, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (onEnterLiveWorld != null) {
            item {
                VyoraPrimaryButton(
                    text = "Enter Live 2.5D World",
                    onClick = onEnterLiveWorld,
                    icon = Icons.Rounded.Public,
                    modifier = Modifier.testTag("portal_enter_live_world_button")
                )
            }
        }

        if (onPlayMiniGame != null) {
            item {
                VyoraPrimaryButton(
                    text = "Play Cosmic Orb Surge",
                    onClick = onPlayMiniGame,
                    icon = Icons.Rounded.SportsEsports,
                    modifier = Modifier.testTag("portal_play_minigame_button")
                )
            }
        }

        item {
            VyoraPrimaryButton(
                text = "Exit World & Save Visit (${timerText})",
                onClick = onExitWorld,
                icon = Icons.AutoMirrored.Rounded.ExitToApp,
                modifier = Modifier.testTag("portal_exit_world_button")
            )
        }
    }

    if (showInviteDialog) {
        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Invite Friends to ${portal.title}") },
            text = {
                if (friends.isEmpty()) {
                    Text("Connect with friends in Discover to invite them into portals.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        friends.forEach { fr ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(fr.displayName.ifBlank { "@${fr.handle}" }, style = MaterialTheme.typography.bodyMedium)
                                TextButton(onClick = {
                                    onInviteFriend(fr.userId, portal.title)
                                    showInviteDialog = false
                                }) {
                                    Text("Invite", color = CyanHighlight)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInviteDialog = false }) { Text("Done") }
            }
        )
    }
}
