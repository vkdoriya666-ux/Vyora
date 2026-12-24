package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AvatarConfig
import com.example.data.model.CreatorItem
import com.example.data.model.MediaAsset
import com.example.data.model.Mission
import com.example.data.model.MysteryCase
import com.example.data.model.UserProfile
import com.example.data.model.VirtualWorld
import com.example.ui.theme.AmberFlare
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.GlassOutline
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.VipGold
import com.example.ui.theme.VipGoldDeep

@Composable
fun VyoraSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.45f))
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = CyanHighlight, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = CyanHighlight)
    }
}

@Composable
fun VyoraIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    bordered: Boolean = false
) {
    IconButton(
        onClick = onClick,
        modifier = if (bordered) {
            modifier.border(1.dp, GlassOutline.copy(alpha = 0.6f), CircleShape)
        } else {
            modifier
        }
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = tint)
    }
}

@Composable
fun VyoraSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Search VYORA...",
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search", tint = CyanHighlight) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyanHighlight,
            unfocusedBorderColor = GlassOutline,
            cursorColor = CyanHighlight,
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f)
        )
    )
}

@Composable
fun <T> VyoraFilterPanel(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val active = option == selected
            FilterChip(
                selected = active,
                onClick = { onSelect(option) },
                label = { Text(labelOf(option)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricViolet.copy(alpha = 0.34f),
                    selectedLabelColor = CyanHighlight
                )
            )
        }
    }
}

@Composable
fun VyoraUniverseCard(
    badge: String,
    title: String,
    subtitle: String,
    accent: Color = ElectricViolet,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    VyoraGlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = accent.copy(alpha = 0.55f),
        onClick = onClick
    ) {
        VyoraBadge(label = badge, color = accent)
        Spacer(modifier = Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun VyoraWorldCard(
    world: VirtualWorld,
    onReport: (() -> Unit)? = null,
    onOpen: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    VyoraGlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = CyanHighlight.copy(alpha = 0.38f),
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(world.title, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VyoraBadge(label = world.theme, color = CyanHighlight)
                    VyoraBadge(label = world.visibility, color = ElectricViolet)
                }
            }
            if (onReport != null) {
                VyoraIconButton(
                    icon = Icons.Rounded.Flag,
                    contentDescription = "Report world",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onReport
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            world.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun VyoraAvatarCard(
    avatar: AvatarConfig,
    modifier: Modifier = Modifier
) {
    val accentColor = try {
        Color(android.graphics.Color.parseColor(avatar.accentHex))
    } catch (_: Exception) {
        ElectricViolet
    }
    VyoraGlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = accentColor.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.2f))
                        .border(1.5.dp, accentColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = accentColor)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(avatar.name, style = MaterialTheme.typography.titleMedium)
                    Text(avatar.style, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            VyoraBadge(label = if (avatar.selected) "ACTIVE" else "SAVED", color = accentColor)
        }
    }
}

@Composable
fun VyoraMissionCard(
    mission: Mission,
    onActionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    VyoraGlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = ElectricViolet.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(mission.title, style = MaterialTheme.typography.titleMedium)
                Text(mission.category, style = MaterialTheme.typography.labelSmall, color = CyanHighlight)
            }
            VyoraBadge(label = mission.difficulty, color = ElectricViolet)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            mission.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { if (mission.status == "COMPLETED") 1f else 0.15f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = if (mission.status == "COMPLETED") EmeraldPulse else CyanHighlight,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VyoraBadge(label = "+${mission.rewardXp} XP", color = EmeraldPulse)
                VyoraBadge(label = "+${mission.rewardCredits} CR", color = CyanHighlight)
            }
            if (onActionLabel != null && onAction != null && mission.status != "COMPLETED") {
                TextButton(onClick = onAction) {
                    Text(onActionLabel, color = CyanHighlight)
                }
            }
        }
    }
}

@Composable
fun VyoraMysteryCard(
    mystery: MysteryCase,
    modifier: Modifier = Modifier,
    isSolved: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    VyoraGlassCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        borderColor = (if (isSolved) EmeraldPulse else VipGold).copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(mystery.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            VyoraBadge(
                label = if (isSolved) "SOLVED" else mystery.difficulty,
                color = if (isSolved) EmeraldPulse else AmberFlare
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            mystery.synopsis,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VyoraBadge(label = "${mystery.clueCount} CLUES", color = VipGold)
            VyoraBadge(label = "+${mystery.rewardXp} XP", color = EmeraldPulse)
            if (onClick != null) {
                VyoraBadge(label = if (isSolved) "REPLAY" else "PLAY", color = CyanHighlight)
            }
        }
    }
}

@Composable
fun VyoraCreatorCard(
    item: CreatorItem,
    modifier: Modifier = Modifier
) {
    VyoraGlassCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${item.category} • ${item.priceCredits} CR",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            VyoraBadge(
                label = item.status,
                color = if (item.status == "APPROVED") EmeraldPulse else ElectricBlue
            )
        }
    }
}

@Composable
fun VyoraPremiumMembershipCard(
    tier: String,
    creditsBalance: Long,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(listOf(VipGold, VipGoldDeep, ElectricViolet.copy(alpha = 0.4f))),
                shape = RoundedCornerShape(22.dp)
            ),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(VipGold.copy(alpha = 0.16f), ElectricViolet.copy(alpha = 0.12f))
                    )
                )
                .padding(18.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = "VIP", tint = VipGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("VYORA PASS", style = MaterialTheme.typography.titleMedium, color = VipGold)
                    }
                    VyoraBadge(label = tier, color = VipGold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Verified Balance: $creditsBalance CR",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Membership upgrades & credits are strictly server-verified via Google Play Billing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun VyoraProfileHeader(
    displayName: String,
    profile: UserProfile?,
    tier: String,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
    fetchMediaAsset: suspend (String) -> MediaAsset? = { null },
    onPickPhotoClick: (() -> Unit)? = null
) {
    val xp = profile?.xp ?: 0L
    val level = profile?.level ?: 1L
    val xpProgress = ((xp % 500L).toFloat() / 500f).coerceIn(0.05f, 1f)
    val mediaAssetId = profile?.photoUrl?.takeIf { it.startsWith("media:") }?.removePrefix("media:").orEmpty()

    VyoraGlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = ElectricViolet.copy(alpha = 0.55f),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_vyora_profile_aurora),
                contentDescription = "Cosmic aurora profile banner",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, MidnightVoid.copy(alpha = 0.85f))
                        )
                    )
            )
        }
        Column(modifier = Modifier.padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(ElectricViolet, ElectricBlue, CyanHighlight)))
                    .then(if (onPickPhotoClick != null) Modifier.clickable(onClick = onPickPhotoClick) else Modifier),
                contentAlignment = Alignment.Center
            ) {
                if (mediaAssetId.isNotBlank()) {
                    SyncedMediaImage(
                        assetId = mediaAssetId,
                        fetchAsset = fetchMediaAsset,
                        contentDescription = "Profile photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Person, contentDescription = "Avatar", tint = Color.White, modifier = Modifier.size(34.dp))
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(displayName, style = MaterialTheme.typography.titleLarge)
                Text(
                    if (profile != null) "@${profile.handle} • ${profile.archetype}" else "Explorer",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyanHighlight
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VyoraBadge(label = tier, color = if (tier == "FREE") ElectricViolet else VipGold)
                    VyoraBadge(label = "LVL $level", color = EmeraldPulse)
                }
            }
            VyoraIconButton(
                icon = Icons.Rounded.Edit,
                contentDescription = "Edit profile",
                tint = CyanHighlight,
                bordered = true,
                onClick = onEditClick
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Level Progress", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$xp XP", style = MaterialTheme.typography.labelSmall, color = CyanHighlight)
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { xpProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50)),
            color = CyanHighlight,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
        }
    }
}

@Composable
fun VyoraConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirm",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(title) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmLabel, color = CyanHighlight) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun VyoraLoadingSkeleton(
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val alpha = if (reducedMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "skeleton")
        val anim by transition.animateFloat(
            initialValue = 0.28f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
            label = "shimmer"
        )
        anim
    }

    VyoraGlassCard(modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(14.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(GlassOutline.copy(alpha = alpha))
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(GlassOutline.copy(alpha = alpha * 0.85f))
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(12.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(GlassOutline.copy(alpha = alpha * 0.7f))
        )
    }
}
