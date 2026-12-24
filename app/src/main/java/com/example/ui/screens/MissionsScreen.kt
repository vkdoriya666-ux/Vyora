package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UiState
import com.example.data.model.Mission
import com.example.data.model.MysteryCase
import com.example.data.model.UserProfile
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraEmptyState
import com.example.ui.components.VyoraErrorState
import com.example.ui.components.VyoraFilterPanel
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraLoadingState
import com.example.ui.components.VyoraMissionCard
import com.example.ui.components.VyoraMysteryCard
import com.example.ui.components.VyoraPrimaryButton
import com.example.ui.components.VyoraSectionHeader
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.VipGold

private enum class MissionFilter(val label: String) {
    ACTIVE("Active"),
    SQUAD("Squad"),
    MYSTERY("Mystery"),
    LEADERBOARD("Leaderboard")
}

@Composable
fun MissionsScreen(
    currentUserId: String,
    missionsState: UiState<List<Mission>>,
    mysteriesState: UiState<List<MysteryCase>>,
    publicProfilesState: UiState<List<UserProfile>>,
    solvedMysteryIds: Set<String> = emptySet(),
    onOpenMystery: (MysteryCase) -> Unit = {},
    onCreateMission: (title: String, desc: String, category: String, difficulty: String, xp: Long, credits: Long) -> Unit,
    onCompleteMission: (String) -> Unit
) {
    var filter by remember { mutableStateOf(MissionFilter.ACTIVE) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Squad") }
    var difficulty by remember { mutableStateOf("VANGUARD") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Missions & Mysteries", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Active quests, squad raids, mysteries & live XP leaderboard",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            VyoraPrimaryButton(
                text = "Launch New Mission",
                icon = Icons.Rounded.Add,
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("launch_mission_button")
            )
        }

        item {
            VyoraFilterPanel(
                options = MissionFilter.entries,
                selected = filter,
                labelOf = { it.label },
                onSelect = { filter = it }
            )
        }

        when (filter) {
            MissionFilter.ACTIVE, MissionFilter.SQUAD -> {
                when (missionsState) {
                    is UiState.Loading -> item { VyoraLoadingState("Loading missions...") }
                    is UiState.Error -> item { VyoraErrorState(missionsState.message) }
                    is UiState.Success -> {
                        val filtered = if (filter == MissionFilter.SQUAD) {
                            missionsState.data.filter {
                                it.category.contains("squad", ignoreCase = true) ||
                                    it.category.contains("co-op", ignoreCase = true)
                            }
                        } else {
                            missionsState.data
                        }
                        if (filtered.isEmpty()) {
                            item {
                                VyoraEmptyState(
                                    title = if (filter == MissionFilter.SQUAD) "No Squad Missions" else "No Active Missions",
                                    subtitle = "Tap Launch New Mission above to publish the first expedition.",
                                    icon = Icons.Rounded.Flag
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { mission ->
                                // Only show Complete action to owner (matches Firestore RBAC rules)
                                val canComplete = mission.ownerId == currentUserId && mission.status != "COMPLETED"
                                VyoraMissionCard(
                                    mission = mission,
                                    onActionLabel = if (canComplete) "Mark Complete" else null,
                                    onAction = if (canComplete) ({ onCompleteMission(mission.id) }) else null
                                )
                            }
                        }
                    }
                }
            }

            MissionFilter.MYSTERY -> {
                item {
                    Image(
                        painter = painterResource(id = R.drawable.img_vyora_mystery_portal),
                        contentDescription = "Orbital mystery artifact",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(20.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                when (mysteriesState) {
                    is UiState.Loading -> item { VyoraLoadingState("Decrypting cases...") }
                    is UiState.Error -> item { VyoraErrorState(mysteriesState.message) }
                    is UiState.Success -> {
                        if (mysteriesState.data.isEmpty()) {
                            item {
                                VyoraEmptyState(
                                    title = "No Active Mystery Cases",
                                    subtitle = "New mystery adventures will appear here soon.",
                                    icon = Icons.Rounded.Search
                                )
                            }
                        } else {
                            items(mysteriesState.data, key = { it.id }) { m ->
                                VyoraMysteryCard(
                                    mystery = m,
                                    isSolved = m.id in solvedMysteryIds,
                                    onClick = { onOpenMystery(m) }
                                )
                            }
                        }
                    }
                }
            }

            MissionFilter.LEADERBOARD -> {
                item {
                    VyoraSectionHeader(
                        title = "Live XP Leaderboard",
                        subtitle = "Top explorers across the VYORA universe"
                    )
                }
                when (publicProfilesState) {
                    is UiState.Loading -> item { VyoraLoadingState("Ranking explorers...") }
                    is UiState.Error -> item { VyoraErrorState(publicProfilesState.message) }
                    is UiState.Success -> {
                        val ranked = publicProfilesState.data.sortedByDescending { it.xp }
                        if (ranked.isEmpty()) {
                            item {
                                VyoraEmptyState(
                                    title = "Leaderboard Initializing",
                                    subtitle = "No scores are fabricated. Explorers appear here once profiles are created.",
                                    icon = Icons.Rounded.EmojiEvents
                                )
                            }
                        } else {
                            itemsIndexed(ranked, key = { _, p -> p.userId.ifBlank { p.id } }) { index, prof ->
                                val rankColor = when (index) {
                                    0 -> VipGold
                                    1 -> CyanHighlight
                                    2 -> ElectricViolet
                                    else -> EmeraldPulse
                                }
                                VyoraGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    borderColor = rankColor.copy(alpha = if (index < 3) 0.6f else 0.3f)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            VyoraBadge(label = "#${index + 1}", color = rankColor)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    prof.displayName.ifBlank { prof.handle },
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                                Text(
                                                    "@${prof.handle} • ${prof.archetype} • LVL ${prof.level}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        VyoraBadge(label = "${prof.xp} XP", color = rankColor)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Deploy New Mission") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(100) },
                        label = { Text("Mission Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it.take(500) },
                        label = { Text("Objective") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Squad", "Solo", "Explorer").forEach { c ->
                            FilterChip(
                                selected = category == c,
                                onClick = { category = c },
                                label = { Text(c) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                                    selectedLabelColor = CyanHighlight
                                )
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("INITIATE", "VANGUARD", "APEX").forEach { d ->
                            FilterChip(
                                selected = difficulty == d,
                                onClick = { difficulty = d },
                                label = { Text(d.take(4)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                                    selectedLabelColor = CyanHighlight
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = title.trim().length >= 2 && description.trim().length >= 4,
                    onClick = {
                        onCreateMission(title, description, category, difficulty, 250L, 100L)
                        title = ""
                        description = ""
                        showCreateDialog = false
                    }
                ) {
                    Text("Deploy", color = CyanHighlight)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}
