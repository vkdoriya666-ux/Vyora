package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.UiState
import com.example.data.model.Friendship
import com.example.data.model.LiveEvent
import com.example.data.model.Mission
import com.example.data.model.MysteryCase
import com.example.data.model.NotificationItem
import com.example.data.model.UserAccount
import com.example.data.model.UserProfile
import com.example.data.model.VirtualWorld
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraEmptyState
import com.example.ui.components.VyoraErrorState
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraLoadingState
import com.example.ui.components.VyoraMissionCard
import com.example.ui.components.VyoraMysteryCard
import com.example.ui.components.VyoraPrimaryButton
import com.example.ui.components.VyoraSectionHeader
import com.example.ui.components.VyoraStatTile
import com.example.ui.components.VyoraWorldCard
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.VipGold

@Composable
fun UniverseHomeScreen(
    currentUserId: String,
    accountState: UiState<UserAccount?>,
    profileState: UiState<UserProfile?>,
    worldsState: UiState<List<VirtualWorld>>,
    eventsState: UiState<List<LiveEvent>>,
    missionsState: UiState<List<Mission>>,
    mysteriesState: UiState<List<MysteryCase>>,
    friendshipsState: UiState<List<Friendship>>,
    publicProfilesState: UiState<List<UserProfile>>,
    notificationsState: UiState<List<NotificationItem>>,
    onOpenCreate: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenMissions: () -> Unit,
    onOpenVirtualLife: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenSocialFeed: () -> Unit = {},
    onOpenUniverseMap: () -> Unit = {},
    solvedMysteryIds: Set<String> = emptySet(),
    onOpenMystery: (MysteryCase) -> Unit = {},
    onOpenEventRoom: (LiveEvent) -> Unit = {},
    onOpenMarketplace: () -> Unit = {},
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val account = (accountState as? UiState.Success)?.data
    val worlds = (worldsState as? UiState.Success)?.data.orEmpty()
    val missions = (missionsState as? UiState.Success)?.data.orEmpty()
    val mysteries = (mysteriesState as? UiState.Success)?.data.orEmpty()
    val events = (eventsState as? UiState.Success)?.data.orEmpty()
    val friendships = (friendshipsState as? UiState.Success)?.data.orEmpty()
    val publicProfiles = (publicProfilesState as? UiState.Success)?.data.orEmpty()
    val unreadNotifs = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0

    val acceptedFriends = friendships.filter { it.status == "ACCEPTED" }
    val pendingIncoming = friendships.filter { it.status == "PENDING" && it.recipientId == currentUserId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Personalized header with glowing avatar ring
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onOpenVirtualLife)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ElectricViolet, ElectricBlue, CyanHighlight)))
                            .border(1.5.dp, CyanHighlight.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Open Virtual Life",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (profile != null) "Hello, ${profile.displayName.ifBlank { profile.handle }}" else "VYORA",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (profile != null) "@${profile.handle} • LVL ${profile.level}" else "Cosmic Social Universe",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanHighlight
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = onOpenChat,
                        modifier = Modifier.testTag("home_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = "Chat",
                            tint = CyanHighlight
                        )
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifs > 0) {
                                    Badge(containerColor = CyanHighlight, contentColor = MidnightVoid) {
                                        Text("$unreadNotifs")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Notifications",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // Cosmic Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(listOf(ElectricViolet.copy(alpha = 0.7f), CyanHighlight.copy(alpha = 0.5f))),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .clickable(onClick = onOpenCreate)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_vyora_universe_hero),
                    contentDescription = "VYORA cosmic universe hero",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MidnightVoid.copy(alpha = 0.25f),
                                    MidnightVoid.copy(alpha = 0.55f),
                                    MidnightVoid.copy(alpha = 0.94f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VyoraBadge(
                            label = account?.membershipTier ?: "FREE",
                            color = if ((account?.membershipTier ?: "FREE") == "FREE") ElectricViolet else VipGold
                        )
                        VyoraBadge(label = "LIVE SYNC", color = EmeraldPulse)
                    }
                    Column {
                        Text(
                            text = "Build Your Next Realm",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Launch AI-authored worlds, homes, companions, and mysteries with Gemini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        VyoraPrimaryButton(
                            text = "Open AI Architect",
                            onClick = onOpenCreate,
                            icon = Icons.Rounded.AutoAwesome,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_create_button")
                        )
                    }
                }
            }
        }

        // Honest live Firestore metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VyoraStatTile("Worlds", "${worlds.size}", ElectricViolet, Modifier.weight(1f))
                VyoraStatTile("Missions", "${missions.size}", ElectricBlue, Modifier.weight(1f))
                VyoraStatTile("Credits", "${account?.creditsBalance ?: 0}", CyanHighlight, Modifier.weight(1f))
            }
        }

        // Quick access row: Create, Virtual Life, Chat, Discover, Feed
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickAccessTile("Create", Icons.Rounded.AutoAwesome, ElectricViolet, onOpenCreate, Modifier.weight(1f))
                QuickAccessTile("Feed", Icons.Rounded.Public, EmeraldPulse, onOpenSocialFeed, Modifier.weight(1f))
                QuickAccessTile("Chat", Icons.Rounded.ChatBubbleOutline, ElectricBlue, onOpenChat, Modifier.weight(1f))
                QuickAccessTile("Store", Icons.Rounded.Storefront, VipGold, onOpenMarketplace, Modifier.weight(1f))
            }
        }

        // Living Universe Map Portal Banner
        item {
            VyoraGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_living_universe_card"),
                cornerRadius = 20.dp,
                borderColor = CyanHighlight.copy(alpha = 0.65f),
                onClick = onOpenUniverseMap,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(CyanHighlight, ElectricBlue, ElectricViolet))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.TravelExplore, contentDescription = "Living Universe Map", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Living Universe Map", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                VyoraBadge(label = "7 ZONES", color = CyanHighlight)
                            }
                            Text(
                                "Zoom, pan & travel between worlds, mysteries, events & your personal portal",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(Icons.Rounded.Explore, contentDescription = "Enter Map", tint = CyanHighlight)
                }
            }
        }

        // Visual Portal Showcase Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(112.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, ElectricViolet.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenCreate)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_vyora_create_studio),
                        contentDescription = "AI World Studio",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, MidnightVoid.copy(alpha = 0.88f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        VyoraBadge(label = "AI STUDIO", color = ElectricViolet)
                        Text(
                            text = "Forge Worlds",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(112.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, CyanHighlight.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenVirtualLife)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_vyora_virtual_life),
                        contentDescription = "Virtual Life Sky-Lounge",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, MidnightVoid.copy(alpha = 0.88f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        VyoraBadge(label = "LOUNGE", color = CyanHighlight)
                        Text(
                            text = "Virtual Life",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Mystery Portals
        item {
            VyoraSectionHeader(
                title = "Mystery Portals",
                subtitle = "Curated orbital investigation cases",
                actionLabel = "All",
                onAction = onOpenMissions
            )
        }
        when (mysteriesState) {
            is UiState.Loading -> item { VyoraLoadingState("Opening mystery portals...") }
            is UiState.Error -> item { VyoraErrorState(mysteriesState.message) }
            is UiState.Success -> {
                if (mysteries.isEmpty()) {
                    item {
                        VyoraEmptyState(
                            title = "No Mystery Portals Open",
                            subtitle = "New mystery adventures will appear here soon.",
                            icon = Icons.Rounded.TravelExplore
                        )
                    }
                } else {
                    items(mysteries.take(2), key = { it.id }) { mystery ->
                        VyoraMysteryCard(
                            mystery = mystery,
                            isSolved = mystery.id in solvedMysteryIds,
                            onClick = { onOpenMystery(mystery) }
                        )
                    }
                }
            }
        }

        // Active & Daily Missions
        item {
            VyoraSectionHeader(
                title = "Daily Challenges",
                subtitle = "Active quests updated live",
                actionLabel = "Missions",
                onAction = onOpenMissions
            )
        }
        when (missionsState) {
            is UiState.Loading -> item { VyoraLoadingState("Loading challenges...") }
            is UiState.Error -> item { VyoraErrorState(missionsState.message) }
            is UiState.Success -> {
                if (missions.isEmpty()) {
                    item {
                        VyoraEmptyState(
                            title = "No Active Challenges",
                            subtitle = "Deploy your first mission inside the Missions tab.",
                            icon = Icons.Rounded.Public,
                            actionLabel = "Open Missions",
                            onAction = onOpenMissions
                        )
                    }
                } else {
                    items(missions.take(2), key = { it.id }) { mission ->
                        VyoraMissionCard(mission = mission)
                    }
                }
            }
        }

        // Live Events section
        item {
            VyoraSectionHeader(
                title = "Live Events",
                subtitle = "Real-time scheduled universe gatherings",
                actionLabel = "All",
                onAction = onOpenDiscover
            )
        }
        when (eventsState) {
            is UiState.Loading -> item { VyoraLoadingState("Checking live events...") }
            is UiState.Error -> item { VyoraErrorState(eventsState.message) }
            is UiState.Success -> {
                if (events.isEmpty()) {
                    item {
                        VyoraEmptyState(
                            title = "No Live Events Scheduled",
                            subtitle = "Upcoming live events and cosmic summits will appear here.",
                            icon = Icons.Rounded.Event
                        )
                    }
                } else {
                    items(events.take(3), key = { it.id }) { ev ->
                        VyoraGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onOpenEventRoom(ev) },
                            borderColor = (if (ev.status == "LIVE") EmeraldPulse else CyanHighlight).copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ev.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                VyoraBadge(
                                    label = if (ev.status == "LIVE") "LIVE • JOIN" else "${ev.status} • ROOM",
                                    color = if (ev.status == "LIVE") EmeraldPulse else CyanHighlight
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                ev.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Friends Activity (strictly real Firestore friendships)
        item {
            VyoraSectionHeader(
                title = "Friends Activity",
                subtitle = "${acceptedFriends.size} connected • ${pendingIncoming.size} pending",
                actionLabel = "Chat",
                onAction = onOpenChat
            )
        }
        when (friendshipsState) {
            is UiState.Loading -> item { VyoraLoadingState("Syncing social circle...") }
            is UiState.Error -> item { VyoraErrorState(friendshipsState.message) }
            is UiState.Success -> {
                if (acceptedFriends.isEmpty() && pendingIncoming.isEmpty()) {
                    item {
                        VyoraEmptyState(
                            title = "No Friends Connected Yet",
                            subtitle = "Explore creators in Discover to send friend requests and start real-time chat.",
                            icon = Icons.Rounded.Group,
                            actionLabel = "Find Explorers",
                            onAction = onOpenDiscover
                        )
                    }
                } else {
                    items((pendingIncoming + acceptedFriends).take(3), key = { it.id }) { fr ->
                        val otherUid = if (fr.requesterId == currentUserId) fr.recipientId else fr.requesterId
                        val otherProfile = publicProfiles.firstOrNull { it.userId == otherUid }
                        VyoraGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenChat) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        otherProfile?.displayName?.ifBlank { otherProfile.handle } ?: "Explorer ${otherUid.take(6)}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        if (otherProfile != null) "@${otherProfile.handle} • ${otherProfile.archetype}" else "VYORA Connection",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                VyoraBadge(
                                    label = if (fr.status == "PENDING") "REQUEST" else "FRIEND",
                                    color = if (fr.status == "PENDING") VipGold else EmeraldPulse
                                )
                            }
                        }
                    }
                }
            }
        }

        // Featured Worlds Feed
        item {
            VyoraSectionHeader(
                title = "Featured Worlds",
                subtitle = "Published by VYORA Architects",
                actionLabel = "Explore",
                onAction = onOpenDiscover
            )
        }
        when (worldsState) {
            is UiState.Loading -> item { VyoraLoadingState("Scanning orbital worlds...") }
            is UiState.Error -> item { VyoraErrorState(worldsState.message) }
            is UiState.Success -> {
                if (worlds.isEmpty()) {
                    item {
                        VyoraEmptyState(
                            title = "Your Universe Awaits",
                            subtitle = "Be the first Architect to publish a virtual world using Gemini AI.",
                            icon = Icons.Rounded.Public,
                            actionLabel = "Create First World",
                            onAction = onOpenCreate
                        )
                    }
                } else {
                    items(worlds.take(4), key = { it.id }) { world ->
                        VyoraWorldCard(world = world, onOpen = onOpenDiscover)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickAccessTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    VyoraGlassCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        borderColor = accent.copy(alpha = 0.4f),
        onClick = onClick,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
        }
    }
}
