package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UiState
import com.example.data.model.AvatarConfig
import com.example.data.model.CreatorItem
import com.example.data.model.MarketplaceListing
import com.example.data.model.VirtualWorld
import com.example.ui.components.VyoraAvatarCard
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraCreatorCard
import com.example.ui.components.VyoraEmptyState
import com.example.ui.components.VyoraErrorState
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraLoadingState
import com.example.ui.components.VyoraPrimaryButton
import com.example.ui.components.VyoraSectionHeader
import com.example.ui.components.VyoraWorldCard
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MidnightVoid

@Composable
fun VirtualLifeScreen(
    avatarsState: UiState<List<AvatarConfig>>,
    creatorItemsState: UiState<List<CreatorItem>>,
    marketplaceState: UiState<List<MarketplaceListing>>,
    myWorldsState: UiState<List<VirtualWorld>>,
    isBusy: Boolean,
    onSaveAvatar: (name: String, style: String, accentHex: String) -> Unit,
    onOpenCreate: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val reducedMotion = LocalReducedMotion.current
    val ringScale = if (reducedMotion) {
        1f
    } else {
        val anim by rememberInfiniteTransition(label = "portal_ring").animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
            label = "ring_scale"
        )
        anim
    }

    var avatarName by remember { mutableStateOf("") }
    var avatarStyle by remember { mutableStateOf("Celestial") }
    var selectedHex by remember { mutableStateOf("#8B5CF6") }
    val accents = listOf("#8B5CF6", "#4F7DFF", "#22D3EE", "#10B981", "#F5C451")

    val selectedAccent = try {
        Color(android.graphics.Color.parseColor(selectedHex))
    } catch (_: Exception) {
        ElectricViolet
    }

    val avatars = (avatarsState as? UiState.Success)?.data.orEmpty()
    val creatorItems = (creatorItemsState as? UiState.Success)?.data.orEmpty()
    val marketItems = (marketplaceState as? UiState.Success)?.data.orEmpty()
    val myWorlds = (myWorldsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("virtual_life_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Virtual Life", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Avatar showcase, personal home & digital inventory",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Avatar Showcase Portal
        item {
            VyoraGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = selectedAccent.copy(alpha = 0.6f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .scale(ringScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(selectedAccent.copy(alpha = 0.35f), Color.Transparent)
                                )
                            )
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(listOf(selectedAccent, CyanHighlight)),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Avatar preview",
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        VyoraBadge(label = "AVATAR SHOWCASE", color = selectedAccent)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            avatarName.ifBlank { avatars.firstOrNull()?.name ?: "Custom Explorer" },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            "Style: ${avatarStyle.ifBlank { "Celestial" }} • $selectedHex",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Virtual Home Preview Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, CyanHighlight.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenCreate)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_vyora_virtual_life),
                    contentDescription = "Virtual Home orbital sky-lounge preview",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(MidnightVoid.copy(alpha = 0.25f), MidnightVoid.copy(alpha = 0.92f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    VyoraBadge(label = "VIRTUAL HOME BUILDER", color = CyanHighlight)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Personal Sanctuary", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Design rooms, furniture, and orbital lighting with Gemini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Rounded.Home, contentDescription = null, tint = CyanHighlight, modifier = Modifier.size(28.dp))
                    }
                }
            }
        }

        // Avatar Customization Form
        item {
            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Customize Avatar Loadout", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = avatarName,
                    onValueChange = { avatarName = it.take(60) },
                    label = { Text("Loadout Name") },
                    placeholder = { Text("e.g., Astral Vanguard") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("virtual_life_avatar_name"),
                    colors = vyoraTextFieldColors()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = avatarStyle,
                    onValueChange = { avatarStyle = it.take(40) },
                    label = { Text("Style (Celestial, Cyber, Nomad)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = vyoraTextFieldColors()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("Signature Aura", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    accents.forEach { hex ->
                        val c = Color(android.graphics.Color.parseColor(hex))
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedHex = hex }
                                .padding(6.dp)
                                .background(c, CircleShape)
                                .border(
                                    width = if (selectedHex == hex) 2.5.dp else 0.dp,
                                    color = Color.White,
                                    shape = CircleShape
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                VyoraPrimaryButton(
                    text = "Save Avatar Loadout",
                    icon = Icons.Rounded.AutoAwesome,
                    loading = isBusy,
                    enabled = avatarName.trim().length >= 2,
                    onClick = {
                        onSaveAvatar(avatarName.trim(), avatarStyle.trim().ifBlank { "Celestial" }, selectedHex)
                        avatarName = ""
                    },
                    modifier = Modifier.testTag("virtual_life_save_avatar")
                )
            }
        }

        // Saved Avatars Inventory
        item {
            VyoraSectionHeader(
                title = "Saved Avatars",
                subtitle = "${avatars.size} saved loadouts"
            )
        }
        when (avatarsState) {
            is UiState.Loading -> item { VyoraLoadingState("Loading avatars...") }
            is UiState.Error -> item { VyoraErrorState(avatarsState.message) }
            is UiState.Success -> {
                if (avatars.isEmpty()) {
                    item {
                        VyoraEmptyState(
                            title = "No Saved Avatars Yet",
                            subtitle = "Save a custom avatar above to populate your wardrobe.",
                            icon = Icons.Rounded.Person
                        )
                    }
                } else {
                    items(avatars, key = { it.id }) { av ->
                        VyoraAvatarCard(avatar = av)
                    }
                }
            }
        }

        // Digital Fashion & Furniture Inventory
        item {
            VyoraSectionHeader(
                title = "Fashion & Furniture",
                subtitle = "Your submissions & approved marketplace items",
                actionLabel = "Create",
                onAction = onOpenCreate
            )
        }
        if (creatorItems.isEmpty() && marketItems.isEmpty()) {
            item {
                VyoraEmptyState(
                    title = "Wardrobe & Decor Empty",
                    subtitle = "Submit wearables or furniture packs inside Create → Creator Studio.",
                    icon = Icons.Rounded.Checkroom,
                    actionLabel = "Open Creator Studio",
                    onAction = onOpenCreate
                )
            }
        } else {
            items(creatorItems.take(4), key = { "c_${it.id}" }) { item ->
                VyoraCreatorCard(item = item)
            }
            items(marketItems.take(4), key = { "m_${it.id}" }) { listing ->
                VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(listing.title, style = MaterialTheme.typography.titleMedium)
                            Text(listing.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        VyoraBadge(label = "${listing.priceCredits} CR", color = ElectricBlue)
                    }
                }
            }
        }

        // Personal Worlds Entry
        item {
            VyoraSectionHeader(
                title = "My Personal Worlds",
                subtitle = "${myWorlds.size} worlds owned by you",
                actionLabel = "Build",
                onAction = onOpenCreate
            )
        }
        if (myWorlds.isEmpty()) {
            item {
                VyoraEmptyState(
                    title = "No Personal Worlds Yet",
                    subtitle = "Generate and publish a world in Create to enter it here.",
                    icon = Icons.Rounded.Public,
                    actionLabel = "Forge World",
                    onAction = onOpenCreate
                )
            }
        } else {
            items(myWorlds, key = { it.id }) { world ->
                VyoraWorldCard(world = world)
            }
        }
    }
}
