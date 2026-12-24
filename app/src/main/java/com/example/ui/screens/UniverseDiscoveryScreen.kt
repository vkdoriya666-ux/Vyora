package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.model.AiCharacter
import com.example.data.model.CreatorWorld
import com.example.data.model.Friendship
import com.example.data.model.LiveEvent
import com.example.data.model.Mission
import com.example.data.model.MysteryCase
import com.example.data.model.UniversePortalItem
import com.example.data.model.UniverseZone
import com.example.data.model.UserProfile
import com.example.data.model.VirtualWorld
import com.example.data.model.WorldAccessRequest
import com.example.data.model.WorldCategory
import com.example.data.model.WorldFavorite
import com.example.data.model.WorldVisit
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraEmptyState
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraSearchBar
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.VipGold

private enum class DiscoveryFilter(val label: String) {
    TRENDING("Trending"),
    NEW("New"),
    RECOMMENDED("Recommended"),
    FRIENDS("Friends' Worlds"),
    MOST_PLAYED("Most Played"),
    RECENT("Recently Visited"),
    FAVORITES("Favorites"),
    CREATOR("Creator Worlds"),
    EVENTS("Live Events")
}

@Composable
fun UniverseDiscoveryScreen(
    currentUserId: String,
    userInterests: List<String>,
    initialZone: UniverseZone?,
    publicWorldsState: UiState<List<VirtualWorld>>,
    myWorldsState: UiState<List<VirtualWorld>>,
    creatorWorldsState: UiState<List<CreatorWorld>>,
    categoriesState: UiState<List<WorldCategory>>,
    mysteriesState: UiState<List<MysteryCase>>,
    missionsState: UiState<List<Mission>>,
    eventsState: UiState<List<LiveEvent>>,
    charactersState: UiState<List<AiCharacter>>,
    publicProfilesState: UiState<List<UserProfile>>,
    friendshipsState: UiState<List<Friendship>>,
    visitsState: UiState<List<WorldVisit>>,
    favoritesState: UiState<List<WorldFavorite>>,
    incomingRequestsState: UiState<List<WorldAccessRequest>>,
    onOpenPortal: (UniversePortalItem) -> Unit,
    onSubmitCreatorWorld: (title: String, category: String, description: String, rules: String, priceCredits: Long, visibility: String) -> Unit,
    onRespondAccessRequest: (requestId: String, status: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val publicWorlds = (publicWorldsState as? UiState.Success)?.data.orEmpty()
    val myWorlds = (myWorldsState as? UiState.Success)?.data.orEmpty()
    val creatorWorlds = (creatorWorldsState as? UiState.Success)?.data.orEmpty()
    val adminCategories = (categoriesState as? UiState.Success)?.data.orEmpty().filter { it.enabled }
    val mysteries = (mysteriesState as? UiState.Success)?.data.orEmpty()
    val missions = (missionsState as? UiState.Success)?.data.orEmpty()
    val events = (eventsState as? UiState.Success)?.data.orEmpty()
    val characters = (charactersState as? UiState.Success)?.data.orEmpty()
    val profiles = (publicProfilesState as? UiState.Success)?.data.orEmpty()
    val friendships = (friendshipsState as? UiState.Success)?.data.orEmpty()
    val visits = (visitsState as? UiState.Success)?.data.orEmpty()
    val favorites = (favoritesState as? UiState.Success)?.data.orEmpty()
    val incomingRequests = (incomingRequestsState as? UiState.Success)?.data.orEmpty().filter { it.status == "PENDING" }

    val profileLookup = remember(profiles) { profiles.associateBy { it.userId } }
    val friendUids = remember(friendships, currentUserId) {
        friendships.filter { it.status == "ACCEPTED" }
            .map { if (it.requesterId == currentUserId) it.recipientId else it.requesterId }
            .toSet()
    }
    val favoriteIds = remember(favorites) { favorites.map { it.worldId }.toSet() }
    val recentVisitOrder = remember(visits) { visits.map { it.worldId }.distinct() }

    val allPortals = remember(publicWorlds, myWorlds, creatorWorlds, mysteries, missions, events, characters, profileLookup) {
        buildUniversePortals(publicWorlds, myWorlds, creatorWorlds, mysteries, missions, events, characters, profileLookup)
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(DiscoveryFilter.TRENDING) }
    var selectedZone by remember { mutableStateOf(initialZone) }
    var page by remember { mutableIntStateOf(0) }
    var showSubmitCreatorDialog by remember { mutableStateOf(false) }

    val filteredPortals = remember(allPortals, searchQuery, selectedFilter, selectedZone, friendUids, favoriteIds, recentVisitOrder, userInterests) {
        val q = searchQuery.trim().lowercase()
        val byZone = if (selectedZone == null) allPortals else allPortals.filter { it.zone == selectedZone }
        val byQuery = if (q.isEmpty()) byZone else byZone.filter {
            it.title.lowercase().contains(q) ||
                it.creatorLabel.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.zone.title.lowercase().contains(q)
        }
        when (selectedFilter) {
            DiscoveryFilter.TRENDING -> byQuery.sortedByDescending { (it.visitCount * 2L) + (it.favoriteCount * 3L) + (if (it.featured) 50L else 0L) }
            DiscoveryFilter.NEW -> byQuery.sortedByDescending {
                it.sourceWorld?.createdAt?.seconds ?: it.sourceCreatorWorld?.createdAt?.seconds ?: it.sourceEvent?.createdAt?.seconds ?: 0L
            }
            DiscoveryFilter.RECOMMENDED -> byQuery.sortedByDescending { item ->
                val interestScore = userInterests.count { intr ->
                    item.title.contains(intr, true) || item.description.contains(intr, true) || item.zone.title.contains(intr, true)
                }
                interestScore * 10L + (if (item.featured) 5L else 0L) + item.favoriteCount
            }
            DiscoveryFilter.FRIENDS -> byQuery.filter { it.creatorId in friendUids }
            DiscoveryFilter.MOST_PLAYED -> byQuery.sortedByDescending { it.visitCount }
            DiscoveryFilter.RECENT -> byQuery.filter { (it.sourceWorld?.id ?: it.id) in recentVisitOrder }
                .sortedBy { recentVisitOrder.indexOf(it.sourceWorld?.id ?: it.id) }
            DiscoveryFilter.FAVORITES -> byQuery.filter { (it.sourceWorld?.id ?: it.id) in favoriteIds }
            DiscoveryFilter.CREATOR -> byQuery.filter { it.portalKind == "CREATOR_WORLD" }
            DiscoveryFilter.EVENTS -> byQuery.filter { it.portalKind == "EVENT" }
        }
    }

    val pageSize = 8
    val pageCount = ((filteredPortals.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    val safePage = page.coerceIn(0, pageCount - 1)
    val pagedPortals = remember(filteredPortals, safePage) {
        filteredPortals.drop(safePage * pageSize).take(pageSize)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("universe_discovery_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("World Discovery", style = MaterialTheme.typography.headlineSmall)
                        Text("${filteredPortals.size} portals matched", style = MaterialTheme.typography.labelSmall, color = CyanHighlight)
                    }
                }
                TextButton(
                    onClick = { showSubmitCreatorDialog = true },
                    modifier = Modifier.testTag("submit_creator_world_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Submit", color = VipGold)
                }
            }
        }

        item {
            VyoraSearchBar(
                query = searchQuery,
                onQueryChange = {
                    searchQuery = it
                    page = 0
                },
                placeholder = "Search worlds, creators, or zones..."
            )
        }

        // Discovery Sort / Collection Tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiscoveryFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = {
                            selectedFilter = filter
                            page = 0
                        },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                            selectedLabelColor = CyanHighlight
                        )
                    )
                }
            }
        }

        // Zone / Admin-Managed Category Filters
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedZone == null,
                    onClick = {
                        selectedZone = null
                        page = 0
                    },
                    label = { Text("All Zones") }
                )
                UniverseZone.entries.forEach { zone ->
                    FilterChip(
                        selected = selectedZone == zone,
                        onClick = {
                            selectedZone = if (selectedZone == zone) null else zone
                            page = 0
                        },
                        label = { Text(zone.title) }
                    )
                }
                adminCategories.forEach { cat ->
                    val z = UniverseZone.fromId(cat.zoneKey)
                    FilterChip(
                        selected = false,
                        onClick = {
                            selectedZone = z
                            searchQuery = cat.name
                            page = 0
                        },
                        label = { Text(cat.name) }
                    )
                }
            }
        }

        // Pending Incoming World Access Requests for Owner
        if (incomingRequests.isNotEmpty()) {
            item {
                VyoraGlassCard(borderColor = VipGold.copy(alpha = 0.6f)) {
                    Text("Incoming Entry Requests (${incomingRequests.size})", style = MaterialTheme.typography.titleSmall, color = VipGold)
                    Spacer(modifier = Modifier.height(6.dp))
                    incomingRequests.forEach { req ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(req.requesterName.ifBlank { "Explorer" }, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                Text("${req.worldTitle} ${if (req.message.isNotBlank()) "• ${req.message}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row {
                                TextButton(onClick = { onRespondAccessRequest(req.id, "APPROVED") }) {
                                    Text("Approve", color = EmeraldPulse)
                                }
                                TextButton(onClick = { onRespondAccessRequest(req.id, "REJECTED") }) {
                                    Text("Reject", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (pagedPortals.isEmpty()) {
            item {
                VyoraEmptyState(
                    title = "No Portals Found",
                    subtitle = "Try clearing filters or submit a new world portal.",
                    icon = Icons.Rounded.Public
                )
            }
        } else {
            items(pagedPortals, key = { it.id }) { portal ->
                val isFav = (portal.sourceWorld?.id ?: portal.id) in favoriteIds
                VyoraGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = portal.zone.accentColor.copy(alpha = 0.45f),
                    onClick = { onOpenPortal(portal) },
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = drawableForZone(portal.zone)),
                            contentDescription = portal.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    portal.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (portal.featured) VyoraBadge(label = "FEATURED", color = VipGold)
                                if (portal.visibility != "PUBLIC") {
                                    Icon(Icons.Rounded.Lock, contentDescription = portal.visibility, tint = VipGold, modifier = Modifier.size(14.dp))
                                }
                                if (isFav) {
                                    Icon(Icons.Rounded.Favorite, contentDescription = "Favorite", tint = Color(0xFFF472B6), modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                "by ${portal.creatorLabel} • ${portal.zone.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CyanHighlight
                            )
                            Text(
                                portal.description.ifBlank { portal.subtitle },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("${portal.visitCount} visits", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${portal.favoriteCount} favs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Rounded.Group, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(12.dp))
                                    Text("${portal.participantCount} active", style = MaterialTheme.typography.labelSmall, color = EmeraldPulse)
                                }
                            }
                        }
                    }
                }
            }

            if (pageCount > 1) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { page = (safePage - 1).coerceAtLeast(0) }, enabled = safePage > 0) {
                            Text("Previous", color = CyanHighlight)
                        }
                        Text("Page ${safePage + 1} / $pageCount", style = MaterialTheme.typography.labelMedium)
                        TextButton(onClick = { page = (safePage + 1).coerceAtMost(pageCount - 1) }, enabled = safePage < pageCount - 1) {
                            Text("Next", color = CyanHighlight)
                        }
                    }
                }
            }
        }
    }

    if (showSubmitCreatorDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var rules by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("0") }
        var zone by remember { mutableStateOf(UniverseZone.CREATOR_GALAXY) }
        AlertDialog(
            onDismissRequest = { showSubmitCreatorDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Submit Creator World") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("World Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rules, onValueChange = { rules = it }, label = { Text("Rules") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = price, onValueChange = { price = it.filter(Char::isDigit) }, label = { Text("Credits (0 = Free)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        UniverseZone.entries.forEach { z ->
                            FilterChip(selected = zone == z, onClick = { zone = z }, label = { Text(z.title) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSubmitCreatorWorld(
                                title.trim(),
                                zone.id,
                                desc.trim(),
                                rules.trim(),
                                price.toLongOrNull() ?: 0L,
                                "PUBLIC"
                            )
                            showSubmitCreatorDialog = false
                        }
                    }
                ) { Text("Submit for Review", color = CyanHighlight) }
            },
            dismissButton = { TextButton(onClick = { showSubmitCreatorDialog = false }) { Text("Cancel") } }
        )
    }
}
