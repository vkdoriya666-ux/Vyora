package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UiState
import com.example.data.model.AiCharacter
import com.example.data.model.Friendship
import com.example.data.model.LiveEvent
import com.example.data.model.MarketplaceListing
import com.example.data.model.MysteryCase
import com.example.data.model.UserBlock
import com.example.data.model.UserPresence
import com.example.data.model.UserProfile
import com.example.data.model.VirtualWorld
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraEmptyState
import com.example.ui.components.VyoraErrorState
import com.example.ui.components.VyoraFilterPanel
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraIconButton
import com.example.ui.components.VyoraLoadingState
import com.example.ui.components.VyoraMysteryCard
import com.example.ui.components.VyoraSearchBar
import com.example.ui.components.VyoraWorldCard
import com.example.ui.theme.AmberFlare
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.VipGold
import com.example.viewmodel.CompanionChatState

private enum class DiscoverTab(val label: String) {
    WORLDS("Worlds"),
    EXPLORERS("Explorers"),
    COMPANIONS("AI Companions"),
    MYSTERIES("Mysteries"),
    MARKETPLACE("Marketplace"),
    EVENTS("Events")
}

@Composable
fun DiscoverScreen(
    currentUserId: String,
    currentUserInterests: List<String> = emptyList(),
    worldsState: UiState<List<VirtualWorld>>,
    publicProfilesState: UiState<List<UserProfile>>,
    friendshipsState: UiState<List<Friendship>>,
    charactersState: UiState<List<AiCharacter>>,
    mysteriesState: UiState<List<MysteryCase>>,
    marketplaceState: UiState<List<MarketplaceListing>>,
    eventsState: UiState<List<LiveEvent>>,
    blocksState: UiState<List<UserBlock>> = UiState.Success(emptyList()),
    presenceState: UiState<List<UserPresence>> = UiState.Success(emptyList()),
    companionChatState: CompanionChatState,
    onChatCompanion: (AiCharacter, String) -> Unit,
    onResetCompanionChat: () -> Unit,
    onAddFriend: (String) -> Unit,
    onMessageUser: (title: String, otherUid: String) -> Unit,
    onBlockUser: (blockedUid: String, label: String) -> Unit = { _, _ -> },
    onReport: (targetType: String, targetId: String, reason: String) -> Unit,
    solvedMysteryIds: Set<String> = emptySet(),
    onOpenMystery: (MysteryCase) -> Unit = {},
    onOpenEventRoom: (LiveEvent) -> Unit = {},
    onOpenMarketplace: () -> Unit = {},
    onOpenSocialFeed: () -> Unit = {},
    onOpenCreate: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(DiscoverTab.WORLDS) }
    var query by remember { mutableStateOf("") }
    var sortAlphabetical by remember { mutableStateOf(false) }
    var filterSharedInterests by remember { mutableStateOf(false) }
    var activeCompanion by remember { mutableStateOf<AiCharacter?>(null) }
    var previewProfile by remember { mutableStateOf<UserProfile?>(null) }
    var chatInput by remember { mutableStateOf("") }

    val friendships = (friendshipsState as? UiState.Success)?.data.orEmpty()
    val blockedIds = (blocksState as? UiState.Success)?.data?.map { it.blockedId }?.toSet().orEmpty()
    val onlineIds = (presenceState as? UiState.Success)?.data?.filter { it.online && it.showPresence }?.map { it.userId }?.toSet().orEmpty()
    val allWorlds = (worldsState as? UiState.Success)?.data.orEmpty()
    val myInterestSet = remember(currentUserInterests) { currentUserInterests.map { it.lowercase() }.toSet() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Discover", style = MaterialTheme.typography.headlineLarge)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "Explore realms, trending creators, mysteries, and AI companions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilterChip(
                    selected = sortAlphabetical,
                    onClick = { sortAlphabetical = !sortAlphabetical },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (sortAlphabetical) "A–Z" else "Recent") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricViolet.copy(alpha = 0.34f),
                        selectedLabelColor = CyanHighlight
                    )
                )
            }
        }

        item {
            VyoraSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Search worlds, explorers, events...",
                modifier = Modifier.testTag("discover_search_input")
            )
        }

        item {
            VyoraGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_social_feed_card"),
                onClick = onOpenSocialFeed,
                borderColor = CyanHighlight.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.DynamicFeed, contentDescription = null, tint = CyanHighlight)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Community Social Feed", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Live posts, world shares, comments & saves",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    VyoraBadge(label = "OPEN", color = EmeraldPulse)
                }
            }
        }

        item {
            VyoraFilterPanel(
                options = DiscoverTab.entries,
                selected = selectedTab,
                labelOf = { it.label },
                onSelect = { selectedTab = it }
            )
        }

        when (selectedTab) {
            DiscoverTab.WORLDS -> {
                item {
                    Image(
                        painter = painterResource(id = R.drawable.img_vyora_world_cyber),
                        contentDescription = "Cyber citadel showcase",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(20.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                when (worldsState) {
                    is UiState.Loading -> item { VyoraLoadingState() }
                    is UiState.Error -> item { VyoraErrorState(worldsState.message) }
                    is UiState.Success -> {
                        val base = worldsState.data.filter {
                            query.isBlank() ||
                                it.title.contains(query, ignoreCase = true) ||
                                it.theme.contains(query, ignoreCase = true)
                        }
                        val filtered = if (sortAlphabetical) base.sortedBy { it.title.lowercase() } else base
                        if (filtered.isEmpty()) {
                            item {
                                VyoraEmptyState(
                                    title = "No Worlds Found",
                                    subtitle = "Create and publish a new virtual realm in the Create studio.",
                                    icon = Icons.Rounded.Public,
                                    actionLabel = "Create World",
                                    onAction = onOpenCreate
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { world ->
                                VyoraWorldCard(
                                    world = world,
                                    onReport = { onReport("world", world.id, "Inappropriate content") }
                                )
                            }
                        }
                    }
                }
            }

            DiscoverTab.EXPLORERS -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = filterSharedInterests,
                            onClick = { filterSharedInterests = !filterSharedInterests },
                            label = { Text("Shared Interests") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricViolet.copy(alpha = 0.34f),
                                selectedLabelColor = CyanHighlight
                            )
                        )
                        FilterChip(
                            selected = !sortAlphabetical,
                            onClick = { sortAlphabetical = false },
                            label = { Text("Trending Creators") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue.copy(alpha = 0.34f),
                                selectedLabelColor = CyanHighlight
                            )
                        )
                    }
                }
                when (publicProfilesState) {
                    is UiState.Loading -> item { VyoraLoadingState("Finding explorers...") }
                    is UiState.Error -> item { VyoraErrorState(publicProfilesState.message) }
                    is UiState.Success -> {
                        val base = publicProfilesState.data.filter { prof ->
                            prof.userId != currentUserId &&
                                prof.userId !in blockedIds &&
                                prof.discoveryEnabled &&
                                (!filterSharedInterests || prof.interests.any { it.lowercase() in myInterestSet }) &&
                                (query.isBlank() ||
                                    prof.displayName.contains(query, ignoreCase = true) ||
                                    prof.handle.contains(query, ignoreCase = true) ||
                                    prof.archetype.contains(query, ignoreCase = true) ||
                                    prof.interests.any { it.contains(query, ignoreCase = true) })
                        }
                        val list = if (sortAlphabetical) {
                            base.sortedBy { it.displayName.lowercase() }
                        } else {
                            base.sortedByDescending { it.xp }
                        }
                        if (list.isEmpty()) {
                            item {
                                VyoraEmptyState(
                                    title = "No Matching Explorers",
                                    subtitle = "Real community profiles appear here automatically based on discovery privacy settings.",
                                    icon = Icons.Rounded.Group
                                )
                            }
                        } else {
                            items(list, key = { it.userId.ifBlank { it.id } }) { prof ->
                                val existing = friendships.firstOrNull { prof.userId in it.memberUids }
                                val isOnline = prof.userId in onlineIds
                                val sharedCount = prof.interests.count { it.lowercase() in myInterestSet }
                                VyoraGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { previewProfile = prof }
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
                                                        .background(ElectricViolet.copy(alpha = 0.22f))
                                                        .border(1.dp, CyanHighlight.copy(alpha = 0.5f), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = CyanHighlight)
                                                }
                                                if (isOnline) {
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
                                                Text(prof.displayName.ifBlank { prof.handle }, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    "@${prof.handle} • ${prof.archetype} • LVL ${prof.level}" +
                                                        if (sharedCount > 0) " • $sharedCount shared" else "",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (existing == null) {
                                                VyoraIconButton(
                                                    icon = Icons.Rounded.PersonAdd,
                                                    contentDescription = "Add friend",
                                                    tint = CyanHighlight,
                                                    onClick = { onAddFriend(prof.userId) }
                                                )
                                            } else {
                                                VyoraBadge(
                                                    label = if (existing.status == "ACCEPTED") "FRIEND" else "PENDING",
                                                    color = if (existing.status == "ACCEPTED") EmeraldPulse else VipGold
                                                )
                                            }
                                            VyoraIconButton(
                                                icon = Icons.Rounded.ChatBubbleOutline,
                                                contentDescription = "Message explorer",
                                                tint = ElectricViolet,
                                                onClick = { onMessageUser(prof.displayName.ifBlank { prof.handle }, prof.userId) }
                                            )
                                        }
                                    }
                                    if (prof.bio.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            prof.bio,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            DiscoverTab.COMPANIONS -> {
                item {
                    Image(
                        painter = painterResource(id = R.drawable.img_vyora_companion_orb),
                        contentDescription = "AI Companion core orb",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(20.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                when (charactersState) {
                    is UiState.Loading -> item { VyoraLoadingState() }
                    is UiState.Error -> item { VyoraErrorState(charactersState.message) }
                    is UiState.Success -> {
                        val base = charactersState.data.filter {
                            query.isBlank() || it.name.contains(query, ignoreCase = true)
                        }
                        val list = if (sortAlphabetical) base.sortedBy { it.name.lowercase() } else base
                        if (list.isEmpty()) {
                            item {
                                VyoraEmptyState(
                                    title = "No AI Companions Yet",
                                    subtitle = "Generate a unique AI companion inside Create using Gemini.",
                                    icon = Icons.Rounded.SmartToy,
                                    actionLabel = "Generate Companion",
                                    onAction = onOpenCreate
                                )
                            }
                        } else {
                            items(list, key = { it.id }) { companion ->
                                VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(companion.name, style = MaterialTheme.typography.titleMedium)
                                            VyoraBadge(label = companion.archetype, color = ElectricViolet)
                                        }
                                        TextButton(
                                            onClick = {
                                                onResetCompanionChat()
                                                chatInput = ""
                                                activeCompanion = companion
                                            }
                                        ) {
                                            Text("Talk", color = CyanHighlight)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        companion.personality,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            DiscoverTab.MYSTERIES -> {
                item {
                    Image(
                        painter = painterResource(id = R.drawable.img_vyora_mystery_portal),
                        contentDescription = "Orbital mystery portal",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(20.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                when (mysteriesState) {
                    is UiState.Loading -> item { VyoraLoadingState("Decrypting mysteries...") }
                    is UiState.Error -> item { VyoraErrorState(mysteriesState.message) }
                    is UiState.Success -> {
                        val base = mysteriesState.data.filter {
                            query.isBlank() || it.title.contains(query, ignoreCase = true)
                        }
                        val list = if (sortAlphabetical) base.sortedBy { it.title.lowercase() } else base
                        if (list.isEmpty()) {
                            item {
                                VyoraEmptyState(
                                    title = "No Mystery Experiences",
                                    subtitle = "Curated orbital mystery cases appear here once published.",
                                    icon = Icons.Rounded.TravelExplore
                                )
                            }
                        } else {
                            items(list, key = { it.id }) { mystery ->
                                VyoraMysteryCard(
                                    mystery = mystery,
                                    isSolved = mystery.id in solvedMysteryIds,
                                    onClick = { onOpenMystery(mystery) }
                                )
                            }
                        }
                    }
                }
            }

            DiscoverTab.MARKETPLACE -> {
                item {
                    VyoraGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("discover_open_marketplace_store"),
                        onClick = onOpenMarketplace,
                        borderColor = VipGold.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = VipGold)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Marketplace & Pass", style = MaterialTheme.typography.titleMedium)
                                    Text("Memberships, credits, inventory & orders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            VyoraBadge(label = "OPEN", color = VipGold)
                        }
                    }
                }
                when (marketplaceState) {
                    is UiState.Loading -> item { VyoraLoadingState() }
                    is UiState.Error -> item { VyoraErrorState(marketplaceState.message) }
                    is UiState.Success -> {
                        val base = marketplaceState.data.filter {
                            query.isBlank() || it.title.contains(query, ignoreCase = true)
                        }
                        val list = if (sortAlphabetical) base.sortedBy { it.title.lowercase() } else base
                        if (list.isEmpty()) {
                            item {
                                VyoraEmptyState(
                                    title = "Marketplace Is Empty",
                                    subtitle = "Submit items from Creator Studio. Approved items appear here once verified by Moderators.",
                                    icon = Icons.Rounded.Storefront,
                                    actionLabel = "Submit Creator Item",
                                    onAction = onOpenCreate
                                )
                            }
                        } else {
                            items(list, key = { it.id }) { item ->
                                VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                                            VyoraBadge(label = item.category, color = ElectricBlue)
                                        }
                                        Text(
                                            "${item.priceCredits} CR",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CyanHighlight
                                        )
                                    }
                                    if (item.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            item.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            DiscoverTab.EVENTS -> {
                when (eventsState) {
                    is UiState.Loading -> item { VyoraLoadingState() }
                    is UiState.Error -> item { VyoraErrorState(eventsState.message) }
                    is UiState.Success -> {
                        val base = eventsState.data.filter {
                            query.isBlank() || it.title.contains(query, ignoreCase = true)
                        }
                        val list = if (sortAlphabetical) base.sortedBy { it.title.lowercase() } else base
                        if (list.isEmpty()) {
                            item {
                                VyoraEmptyState(
                                    title = "No Live Events",
                                    subtitle = "Upcoming universe events will appear here in real time."
                                )
                            }
                        } else {
                            items(list, key = { it.id }) { ev ->
                                VyoraGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onOpenEventRoom(ev) },
                                    borderColor = (if (ev.status == "LIVE") EmeraldPulse else CyanHighlight).copy(alpha = 0.45f)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(ev.title, style = MaterialTheme.typography.titleMedium)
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
            }
        }
    }

    // Real Gemini Companion Chat Dialog
    activeCompanion?.let { companion ->
        AlertDialog(
            onDismissRequest = { activeCompanion = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CyanHighlight)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(companion.name)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        companion.greeting,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    when (companionChatState) {
                        is CompanionChatState.Idle -> Unit
                        is CompanionChatState.Streaming -> VyoraGlassCard {
                            Text(
                                companionChatState.text.ifBlank { "Thinking..." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = CyanHighlight
                            )
                        }
                        is CompanionChatState.Reply -> VyoraGlassCard {
                            Text(
                                companionChatState.text,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        is CompanionChatState.Error -> VyoraErrorState(companionChatState.message)
                    }
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it },
                        label = { Text("Say something...") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (chatInput.isNotBlank()) {
                            onChatCompanion(companion, chatInput)
                        }
                    }
                ) {
                    Text("Send", color = CyanHighlight)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeCompanion = null }) {
                    Text("Close")
                }
            }
        )
    }

    // Explorer Profile Preview Dialog (Add Friend, Message, Block, Report)
    previewProfile?.let { prof ->
        val existing = friendships.firstOrNull { prof.userId in it.memberUids }
        val worldsCreated = allWorlds.count { it.ownerId == prof.userId }
        val isOnline = prof.userId in onlineIds
        AlertDialog(
            onDismissRequest = { previewProfile = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(prof.displayName.ifBlank { prof.handle })
                    if (isOnline) VyoraBadge(label = "ONLINE", color = EmeraldPulse)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("@${prof.handle} • ${prof.archetype} • LVL ${prof.level}", color = CyanHighlight, style = MaterialTheme.typography.labelLarge)
                    if (prof.bio.isNotBlank()) {
                        Text(prof.bio, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        "Public Worlds: $worldsCreated • XP: ${prof.xp}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (prof.interests.isNotEmpty()) {
                        Text(
                            "Interests: ${prof.interests.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricViolet
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                onBlockUser(prof.userId, prof.displayName.ifBlank { prof.handle })
                                previewProfile = null
                            }
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Block", color = MaterialTheme.colorScheme.error)
                        }
                        TextButton(
                            onClick = {
                                onReport("user", prof.userId, "User behavior or profile concern")
                                previewProfile = null
                            }
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = null, tint = AmberFlare)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Report", color = AmberFlare)
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (existing == null) {
                        TextButton(
                            onClick = {
                                onAddFriend(prof.userId)
                                previewProfile = null
                            }
                        ) { Text("Add Friend", color = EmeraldPulse) }
                    }
                    TextButton(
                        onClick = {
                            onMessageUser(prof.displayName.ifBlank { prof.handle }, prof.userId)
                            previewProfile = null
                        }
                    ) { Text("Message", color = CyanHighlight) }
                }
            },
            dismissButton = {
                TextButton(onClick = { previewProfile = null }) { Text("Close") }
            }
        )
    }
}
