package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.core.VyoraNotificationHelper
import com.example.data.model.AiCreation
import com.example.data.model.AvatarConfig
import com.example.data.model.CreatorItem
import com.example.data.model.Friendship
import com.example.data.model.MediaAsset
import com.example.data.model.NotificationItem
import com.example.data.model.UserAccount
import com.example.data.model.UserProfile
import com.example.data.model.VirtualWorld
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraConfirmDialog
import com.example.ui.components.VyoraCreatorCard
import com.example.ui.components.VyoraEmptyState
import com.example.ui.components.VyoraErrorState
import com.example.ui.components.VyoraFilterPanel
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraLoadingState
import com.example.ui.components.VyoraPremiumMembershipCard
import com.example.ui.components.VyoraProfileHeader
import com.example.ui.components.VyoraSectionHeader
import com.example.ui.components.VyoraStatTile
import com.example.ui.components.VyoraWorldCard
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.VipGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    accountState: UiState<UserAccount?>,
    profileState: UiState<UserProfile?>,
    avatarsState: UiState<List<AvatarConfig>>,
    creationsState: UiState<List<AiCreation>>,
    myWorldsState: UiState<List<VirtualWorld>>,
    creatorItemsState: UiState<List<CreatorItem>>,
    friendshipsState: UiState<List<Friendship>>,
    emailVerified: Boolean = false,
    isVerifiedAdmin: Boolean = false,
    onUpdateProfile: (handle: String, displayName: String, archetype: String, bio: String) -> Unit,
    fetchMediaAsset: suspend (String) -> MediaAsset? = { null },
    onUploadAvatarPhoto: (Uri) -> Unit = {},
    onOpenVirtualLife: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenSocialFeed: () -> Unit = {},
    onOpenMarketplace: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdminPortal: () -> Unit
) {
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onUploadAvatarPhoto(uri) }
    val account = (accountState as? UiState.Success)?.data
    val profile = (profileState as? UiState.Success)?.data
    val avatars = (avatarsState as? UiState.Success)?.data.orEmpty()
    val creations = (creationsState as? UiState.Success)?.data.orEmpty()
    val myWorlds = (myWorldsState as? UiState.Success)?.data.orEmpty()
    val collectibles = (creatorItemsState as? UiState.Success)?.data.orEmpty()
    val friendsCount = (friendshipsState as? UiState.Success)?.data?.count { it.status == "ACCEPTED" } ?: 0

    var showEditDialog by remember { mutableStateOf(false) }
    var editName by remember(profile) { mutableStateOf(profile?.displayName ?: account?.displayName.orEmpty()) }
    var editHandle by remember(profile) { mutableStateOf(profile?.handle.orEmpty()) }
    var editArchetype by remember(profile) { mutableStateOf(profile?.archetype ?: "Explorer") }
    var editBio by remember(profile) { mutableStateOf(profile?.bio.orEmpty()) }

    // Real achievement badges derived strictly from Firestore data
    val earnedBadges = buildList {
        if (profile != null) add("Verified Explorer")
        if (myWorlds.isNotEmpty()) add("World Builder")
        if (creations.isNotEmpty()) add("AI Architect")
        if (avatars.isNotEmpty()) add("Identity Shaper")
        if (friendsCount > 0) add("Squad Member")
        if (collectibles.isNotEmpty()) add("Creator")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Profile", style = MaterialTheme.typography.headlineLarge)
                Row {
                    IconButton(onClick = onOpenNotifications) {
                        Icon(Icons.Rounded.Notifications, contentDescription = "Notifications")
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("profile_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                }
            }
        }

        item {
            VyoraProfileHeader(
                displayName = profile?.displayName ?: account?.displayName ?: "Explorer",
                profile = profile,
                tier = account?.membershipTier ?: "FREE",
                onEditClick = { showEditDialog = true },
                fetchMediaAsset = fetchMediaAsset,
                onPickPhotoClick = {
                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VyoraBadge(
                    label = if (emailVerified) "EMAIL VERIFIED" else "EMAIL UNVERIFIED",
                    color = if (emailVerified) EmeraldPulse else VipGold
                )
                if (account?.phoneVerified == true) {
                    VyoraBadge(label = "PHONE VERIFIED", color = CyanHighlight)
                }
            }
        }

        val profileBio = profile?.bio
        if (!profileBio.isNullOrBlank()) {
            item {
                VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        profileBio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VyoraStatTile("Friends", "$friendsCount", EmeraldPulse, Modifier.weight(1f))
                VyoraStatTile("Worlds", "${myWorlds.size}", CyanHighlight, Modifier.weight(1f))
                VyoraStatTile("AI Works", "${creations.size}", ElectricViolet, Modifier.weight(1f))
            }
        }

        // Quick navigation cards to Virtual Life & Chat
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VyoraGlassCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenVirtualLife,
                    borderColor = CyanHighlight.copy(alpha = 0.45f)
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = CyanHighlight)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Virtual Life", style = MaterialTheme.typography.titleMedium)
                    Text("${avatars.size} avatars", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                VyoraGlassCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenChat,
                    borderColor = ElectricBlue.copy(alpha = 0.45f)
                ) {
                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, tint = ElectricBlue)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Chat", style = MaterialTheme.typography.titleMedium)
                    Text("$friendsCount friends", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            VyoraGlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenSocialFeed,
                borderColor = EmeraldPulse.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = EmeraldPulse)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Social Feed & Posts", style = MaterialTheme.typography.titleMedium)
                            Text("Share moments, likes, comments & bookmarks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    VyoraBadge(label = "FEED", color = EmeraldPulse)
                }
            }
        }

        item {
            VyoraGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_open_marketplace"),
                onClick = onOpenMarketplace,
                borderColor = VipGold.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, tint = VipGold)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Marketplace & Pass", style = MaterialTheme.typography.titleMedium)
                            Text("Store, memberships, credits, inventory & orders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    VyoraBadge(label = "STORE", color = VipGold)
                }
            }
        }

        // Earned Achievement Badges
        item {
            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Achievement Badges", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                if (earnedBadges.isEmpty()) {
                    Text(
                        "Complete actions across VYORA to unlock real achievement badges.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        earnedBadges.forEachIndexed { idx, badge ->
                            VyoraBadge(
                                label = badge,
                                color = when (idx % 3) {
                                    0 -> CyanHighlight
                                    1 -> VipGold
                                    else -> ElectricViolet
                                }
                            )
                        }
                    }
                }
            }
        }

        // Created Worlds
        item {
            VyoraSectionHeader(
                title = "Created Worlds",
                subtitle = "${myWorlds.size} published realms"
            )
        }
        if (myWorlds.isEmpty()) {
            item {
                VyoraEmptyState(
                    title = "No Created Worlds Yet",
                    subtitle = "Publish a virtual realm from Create to showcase it here.",
                    icon = Icons.Rounded.Public
                )
            }
        } else {
            items(myWorlds.take(3), key = { it.id }) { world ->
                VyoraWorldCard(world = world)
            }
        }

        // Digital Collectibles
        item {
            VyoraSectionHeader(
                title = "Digital Collectibles",
                subtitle = "${collectibles.size} creator submissions"
            )
        }
        if (collectibles.isEmpty()) {
            item {
                VyoraEmptyState(
                    title = "No Collectibles Yet",
                    subtitle = "Submit wearables or artifacts inside Create → Creator Studio.",
                    icon = Icons.Rounded.AutoAwesome
                )
            }
        } else {
            items(collectibles.take(3), key = { it.id }) { item ->
                VyoraCreatorCard(item = item)
            }
        }

        // Admin Portal Entry — strictly hidden unless verified admin role
        if (isVerifiedAdmin) {
            item {
                VyoraGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenAdminPortal,
                    borderColor = ElectricViolet.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = ElectricViolet)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Admin Portal", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Staff management console",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        VyoraBadge(label = "STAFF", color = ElectricViolet)
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it.take(50) },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                    OutlinedTextField(
                        value = editHandle,
                        onValueChange = { editHandle = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' }.take(24) },
                        label = { Text("Handle") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                    OutlinedTextField(
                        value = editArchetype,
                        onValueChange = { editArchetype = it.take(30) },
                        label = { Text("Archetype") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                    OutlinedTextField(
                        value = editBio,
                        onValueChange = { editBio = it.take(240) },
                        label = { Text("Bio") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = editHandle.trim().length >= 3 && editName.trim().length >= 2,
                    onClick = {
                        onUpdateProfile(editHandle.trim(), editName.trim(), editArchetype.trim(), editBio.trim())
                        showEditDialog = false
                    }
                ) {
                    Text("Save", color = CyanHighlight)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun SettingsScreen(
    accountEmail: String?,
    currentHandle: String? = null,
    emailVerified: Boolean = false,
    phoneVerified: Boolean = false,
    verificationBusy: Boolean = false,
    isVerifiedAdmin: Boolean = false,
    membershipTier: String,
    creditsBalance: Long,
    onSendVerificationEmail: () -> Unit = {},
    onRefreshVerificationStatus: () -> Unit = {},
    onDeleteAccount: (String?) -> Unit = {},
    onTogglePushAlerts: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    onOpenAdminPortal: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    var showSupportDialog by remember { mutableStateOf(false) }
    var legalDialogPrivacy by remember { mutableStateOf<Boolean?>(null) }
    var pushEnabled by remember { mutableStateOf(VyoraNotificationHelper.isPushPreferenceEnabled(context)) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        pushEnabled = granted
        VyoraNotificationHelper.setPushPreferenceEnabled(context, granted)
        onTogglePushAlerts(granted)
    }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Settings", style = MaterialTheme.typography.headlineLarge)
            }
        }

        item {
            VyoraPremiumMembershipCard(
                tier = membershipTier,
                creditsBalance = creditsBalance
            )
        }

        item {
            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = CyanHighlight)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Account & Security", style = MaterialTheme.typography.titleMedium)
                        Text(
                            accountEmail ?: "Signed in with Google",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Your account is protected with verified sign-in, encrypted sessions, and strict privacy controls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            VyoraGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (emailVerified) EmeraldPulse.copy(alpha = 0.55f) else VipGold.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (emailVerified) Icons.Rounded.Verified else Icons.Rounded.Email,
                            contentDescription = null,
                            tint = if (emailVerified) EmeraldPulse else VipGold
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Email Verification", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = when {
                                    accountEmail.isNullOrBlank() -> "No email attached to this account."
                                    emailVerified -> "Verified • Creator Studio unlocked"
                                    else -> "Unverified • Verify before submitting creator items"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    VyoraBadge(
                        label = if (emailVerified) "VERIFIED" else "PENDING",
                        color = if (emailVerified) EmeraldPulse else VipGold
                    )
                }
                if (phoneVerified) {
                    Spacer(modifier = Modifier.height(6.dp))
                    VyoraBadge(label = "PHONE VERIFIED", color = CyanHighlight)
                }
                if (!accountEmail.isNullOrBlank() && !emailVerified) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSendVerificationEmail,
                            enabled = !verificationBusy,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("send_verification_email_button")
                        ) {
                            Text("Resend Email", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onRefreshVerificationStatus,
                            enabled = !verificationBusy,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("refresh_verification_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CyanHighlight)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Refresh", color = CyanHighlight, maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = ElectricViolet)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Privacy & Data Controls", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Public profiles exclude emails and private account data. Private AI creations remain strictly owner-only.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Appearance", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Midnight Black #080812 theme",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    VyoraBadge(
                        label = if (reducedMotion) "REDUCED MOTION" else "FULL MOTION",
                        color = if (reducedMotion) VipGold else CyanHighlight
                    )
                }
            }
        }

        item {
            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, tint = CyanHighlight)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("System Alerts", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Receive device alerts for messages, events & orders",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = pushEnabled,
                        onCheckedChange = { checked ->
                            if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !VyoraNotificationHelper.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                pushEnabled = checked
                                VyoraNotificationHelper.setPushPreferenceEnabled(context, checked)
                                onTogglePushAlerts(checked)
                            }
                        },
                        modifier = Modifier.testTag("settings_push_toggle")
                    )
                }
            }
        }

        item {
            VyoraGlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { showSupportDialog = true }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, tint = CyanHighlight)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Help & Support", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Safety reporting, billing policy & platform notes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Legal & Policies", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(
                            onClick = { legalDialogPrivacy = true },
                            modifier = Modifier.testTag("settings_privacy_policy_button")
                        ) {
                            Text("Privacy Policy", color = CyanHighlight)
                        }
                        TextButton(
                            onClick = { legalDialogPrivacy = false },
                            modifier = Modifier.testTag("settings_terms_button")
                        ) {
                            Text("Terms of Service", color = CyanHighlight)
                        }
                    }
                }
            }
        }

        if (isVerifiedAdmin) {
            item {
                VyoraGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenAdminPortal,
                    borderColor = ElectricViolet.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = ElectricViolet)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Open Admin Portal", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Staff dashboard & moderation tools",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        VyoraBadge(label = "STAFF", color = CyanHighlight)
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { showSignOutConfirm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CyanHighlight)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", color = CyanHighlight)
            }
        }

        item {
            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("delete_account_button")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Delete Account Permanently", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showSupportDialog) {
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("VYORA Support") },
            text = {
                Text(
                    "To report content or worlds, tap the flag icon inside Discover or any world page. " +
                        "Our safety team reviews every report privately.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { showSupportDialog = false }) { Text("Close", color = CyanHighlight) }
            }
        )
    }

    legalDialogPrivacy?.let { isPrivacy ->
        com.example.ui.components.VyoraLegalDialog(
            isPrivacyPolicy = isPrivacy,
            onDismiss = { legalDialogPrivacy = null }
        )
    }

    if (showSignOutConfirm) {
        VyoraConfirmDialog(
            title = "Sign Out of VYORA?",
            message = "Your worlds, missions, avatars, and messages stay safely saved to your account.",
            confirmLabel = "Sign Out",
            onConfirm = {
                showSignOutConfirm = false
                onSignOut()
            },
            onDismiss = { showSignOutConfirm = false }
        )
    }

    if (showDeleteConfirm) {
        VyoraConfirmDialog(
            title = "Delete Your Account?",
            message = "This permanently deletes your username, profile, account data, and sign-in credentials. This action cannot be undone.",
            confirmLabel = "Delete Forever",
            onConfirm = {
                showDeleteConfirm = false
                onDeleteAccount(currentHandle)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<NotificationItem>>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val categories = listOf("ALL", "SOCIAL", "MISSION", "EVENT", "MARKETPLACE", "MEMBERSHIP")
    var selectedCategory by remember { mutableStateOf("ALL") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Notifications", style = MaterialTheme.typography.headlineLarge)
            }
        }

        item {
            VyoraFilterPanel(
                options = categories,
                selected = selectedCategory,
                labelOf = { it.lowercase().replaceFirstChar { ch -> ch.uppercase() } },
                onSelect = { selectedCategory = it }
            )
        }

        when (notificationsState) {
            is UiState.Loading -> item { VyoraLoadingState() }
            is UiState.Error -> item { VyoraErrorState(notificationsState.message) }
            is UiState.Success -> {
                val list = notificationsState.data.filter {
                    selectedCategory == "ALL" || it.category.equals(selectedCategory, ignoreCase = true)
                }
                if (list.isEmpty()) {
                    item {
                        VyoraEmptyState(
                            title = "All Caught Up",
                            subtitle = "System announcements and updates in this category appear here in real time.",
                            icon = Icons.Rounded.Notifications
                        )
                    }
                } else {
                    items(list, key = { it.id }) { notif ->
                        VyoraGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = if (notif.read) MaterialTheme.colorScheme.outlineVariant else CyanHighlight.copy(alpha = 0.6f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VyoraBadge(
                                    label = notif.category,
                                    color = if (notif.read) ElectricBlue else CyanHighlight
                                )
                                Row {
                                    if (!notif.read) {
                                        IconButton(onClick = { onMarkRead(notif.id) }) {
                                            Icon(Icons.Rounded.MarkEmailRead, contentDescription = "Mark read", tint = CyanHighlight)
                                        }
                                    }
                                    IconButton(onClick = { onDelete(notif.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(notif.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                notif.body,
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
