package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.AuthValidation
import com.example.ui.components.CosmicBackground
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraErrorState
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraPrimaryButton
import com.example.ui.theme.AmberFlare
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.GlassOutline
import com.example.ui.theme.VipGold
import com.example.viewmodel.UsernameCheckState

private data class AvatarPreset(
    val id: String,
    val label: String,
    val archetype: String,
    val accent: Color
)

private data class ThemePreset(
    val id: String,
    val label: String,
    val start: Color,
    val end: Color
)

private val AVATAR_PRESETS = listOf(
    AvatarPreset("celestial_01", "Celestial", "Architect", ElectricViolet),
    AvatarPreset("cyber_02", "Cyber Pulse", "Creator", CyanHighlight),
    AvatarPreset("nomad_03", "Star Nomad", "Voyager", ElectricBlue),
    AvatarPreset("guardian_04", "Oracle", "Detective", VipGold),
    AvatarPreset("sentinel_05", "Sentinel", "Sentinel", EmeraldPulse)
)

private val THEME_PRESETS = listOf(
    ThemePreset("MIDNIGHT_VIOLET", "Midnight Violet", ElectricViolet, ElectricBlue),
    ThemePreset("CYBER_CYAN", "Cyber Cyan", CyanHighlight, ElectricBlue),
    ThemePreset("NEBULA_GOLD", "VIP Nebula Gold", VipGold, ElectricViolet),
    ThemePreset("EMERALD_VOID", "Emerald Void", EmeraldPulse, CyanHighlight)
)

private val VISIBILITY_OPTIONS = listOf(
    "PUBLIC" to "Public",
    "FRIENDS_ONLY" to "Friends Only",
    "PRIVATE" to "Private"
)

private val FRIEND_PREF_OPTIONS = listOf(
    "EVERYONE" to "Everyone",
    "FRIENDS_OF_FRIENDS" to "Mutuals",
    "NOBODY" to "Nobody"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSetupWizardScreen(
    initialDisplayName: String,
    initialUsername: String = "",
    usernameStatus: UsernameCheckState,
    isSaving: Boolean,
    onCheckUsername: (String) -> Unit,
    onSave: (
        handle: String,
        displayName: String,
        archetype: String,
        bio: String,
        photoUrl: String?,
        avatarId: String,
        profileTheme: String,
        interests: List<String>,
        profileVisibility: String,
        friendRequestPreference: String,
        discoveryEnabled: Boolean
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 5

    var displayName by remember { mutableStateOf(initialDisplayName.ifBlank { "Explorer" }) }
    var username by remember {
        val seed = initialUsername.ifBlank {
            AuthValidation.normalizeUsername(initialDisplayName.ifBlank { "voyager" })
        }
        mutableStateOf(seed)
    }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var selectedAvatarId by remember { mutableStateOf(AVATAR_PRESETS.first().id) }
    var selectedArchetype by remember { mutableStateOf(AVATAR_PRESETS.first().archetype) }
    var selectedThemeId by remember { mutableStateOf(THEME_PRESETS.first().id) }
    var bio by remember { mutableStateOf("") }
    var selectedInterests by remember { mutableStateOf(setOf("Social Gaming", "AI Creation")) }
    var visibility by remember { mutableStateOf("PUBLIC") }
    var friendPref by remember { mutableStateOf("EVERYONE") }
    var discoveryEnabled by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedPhotoUri = uri
        }
    }

    LaunchedEffect(username) {
        onCheckUsername(username)
    }

    BackHandler(enabled = step > 0) {
        validationError = null
        step--
    }

    CosmicBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VyoraBadge(
                        label = "STEP ${step + 1} OF $totalSteps • PROFILE WIZARD",
                        color = CyanHighlight
                    )
                    Text(
                        text = "${((step + 1) * 100) / totalSteps}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanHighlight
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (step + 1).toFloat() / totalSteps.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = CyanHighlight,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = when (step) {
                        0 -> "Claim Your Identity"
                        1 -> "Style Your Avatar"
                        2 -> "Choose Your Interests"
                        3 -> "Privacy & Discovery"
                        else -> "Confirm & Enter VYORA"
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when (step) {
                        0 -> "Pick your unique @username and display photo. Usernames are reserved atomically."
                        1 -> "Select your cosmic avatar preset, profile theme, and short explorer bio."
                        2 -> "Personalize the worlds, mysteries, and missions surfaced across VYORA."
                        3 -> "Control who sees your public profile, sends requests, and discovers you."
                        else -> "Review your identity before entering VYORA."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(18.dp))

                VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                    AnimatedContent(targetState = step, label = "wizard_step") { currentStep ->
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            when (currentStep) {
                                0 -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(76.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                .border(
                                                    2.dp,
                                                    Brush.linearGradient(listOf(ElectricViolet, CyanHighlight)),
                                                    CircleShape
                                                )
                                                .clickable {
                                                    photoPicker.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (pickedPhotoUri != null) {
                                                AsyncImage(
                                                    model = pickedPhotoUri,
                                                    contentDescription = "Selected profile photo",
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.Person,
                                                    contentDescription = "Default avatar",
                                                    tint = CyanHighlight,
                                                    modifier = Modifier.size(34.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            OutlinedButton(
                                                onClick = {
                                                    photoPicker.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("wizard_pick_photo_button")
                                            ) {
                                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(if (pickedPhotoUri == null) "Choose Photo" else "Change Photo")
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Uses Android Photo Picker (no storage permission needed). Previewed locally until Cloud Storage is enabled.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = displayName,
                                        onValueChange = { displayName = it.take(60) },
                                        label = { Text("Full / Display Name") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wizard_display_name_input"),
                                        colors = vyoraTextFieldColors()
                                    )

                                    OutlinedTextField(
                                        value = username,
                                        onValueChange = { raw ->
                                            username = AuthValidation.normalizeUsername(raw)
                                            validationError = null
                                        },
                                        label = { Text("Unique Username") },
                                        prefix = { Text("@", color = CyanHighlight) },
                                        singleLine = true,
                                        supportingText = {
                                            Text("3–24 chars: lowercase letters, numbers, underscores. 30-day change cooldown.")
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wizard_username_input"),
                                        colors = vyoraTextFieldColors()
                                    )

                                    UsernameStatusRow(status = usernameStatus)
                                }

                                1 -> {
                                    Text("Select Avatar Archetype", style = MaterialTheme.typography.titleMedium)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AVATAR_PRESETS.forEach { preset ->
                                            val selected = selectedAvatarId == preset.id
                                            FilterChip(
                                                selected = selected,
                                                onClick = {
                                                    selectedAvatarId = preset.id
                                                    selectedArchetype = preset.archetype
                                                },
                                                label = { Text("${preset.label} • ${preset.archetype}") },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Rounded.AutoAwesome,
                                                        contentDescription = null,
                                                        tint = if (selected) CyanHighlight else preset.accent,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                                                    selectedLabelColor = CyanHighlight
                                                )
                                            )
                                        }
                                    }

                                    Text("Profile Theme", style = MaterialTheme.typography.titleMedium)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        THEME_PRESETS.forEach { theme ->
                                            val selected = selectedThemeId == theme.id
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        Brush.linearGradient(
                                                            listOf(
                                                                theme.start.copy(alpha = if (selected) 0.45f else 0.16f),
                                                                theme.end.copy(alpha = if (selected) 0.35f else 0.10f)
                                                            )
                                                        )
                                                    )
                                                    .border(
                                                        width = if (selected) 1.5.dp else 1.dp,
                                                        color = if (selected) CyanHighlight else GlassOutline,
                                                        shape = RoundedCornerShape(14.dp)
                                                    )
                                                    .clickable { selectedThemeId = theme.id }
                                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                                            ) {
                                                Text(
                                                    text = theme.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = bio,
                                        onValueChange = { bio = it.take(240) },
                                        label = { Text("Bio / Intro (Optional)") },
                                        minLines = 3,
                                        maxLines = 4,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wizard_bio_input"),
                                        colors = vyoraTextFieldColors()
                                    )
                                }

                                2 -> {
                                    Text(
                                        "Pick at least 1 interest (${selectedInterests.size} selected)",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AuthValidation.INTEREST_OPTIONS.forEach { interest ->
                                            val checked = interest in selectedInterests
                                            FilterChip(
                                                selected = checked,
                                                onClick = {
                                                    selectedInterests = if (checked) {
                                                        selectedInterests - interest
                                                    } else {
                                                        selectedInterests + interest
                                                    }
                                                },
                                                label = { Text(interest) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                                                    selectedLabelColor = CyanHighlight
                                                )
                                            )
                                        }
                                    }
                                }

                                3 -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = CyanHighlight)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Profile Visibility", style = MaterialTheme.typography.titleMedium)
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        VISIBILITY_OPTIONS.forEach { (value, label) ->
                                            FilterChip(
                                                selected = visibility == value,
                                                onClick = {
                                                    visibility = value
                                                    if (value != "PUBLIC") discoveryEnabled = false
                                                },
                                                label = { Text(label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                                                    selectedLabelColor = CyanHighlight
                                                )
                                            )
                                        }
                                    }

                                    Text("Friend Requests", style = MaterialTheme.typography.titleMedium)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FRIEND_PREF_OPTIONS.forEach { (value, label) ->
                                            FilterChip(
                                                selected = friendPref == value,
                                                onClick = { friendPref = value },
                                                label = { Text(label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                                                    selectedLabelColor = CyanHighlight
                                                )
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Public, contentDescription = null, tint = CyanHighlight, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Appear in Discover", style = MaterialTheme.typography.titleSmall)
                                            }
                                            Text(
                                                text = if (visibility == "PUBLIC") "Allow other explorers to find your handle." else "Available only when visibility is Public.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = discoveryEnabled && visibility == "PUBLIC",
                                            enabled = visibility == "PUBLIC",
                                            onCheckedChange = { discoveryEnabled = it }
                                        )
                                    }
                                }

                                else -> {
                                    SummaryRow("Display Name", displayName.trim())
                                    SummaryRow("Username", "@${AuthValidation.normalizeUsername(username)}")
                                    SummaryRow("Archetype", "$selectedArchetype ($selectedAvatarId)")
                                    SummaryRow("Theme", selectedThemeId.replace('_', ' '))
                                    SummaryRow("Interests", selectedInterests.joinToString(", ").ifBlank { "None" })
                                    SummaryRow("Visibility", visibility.replace('_', ' '))
                                    SummaryRow("Friend Requests", friendPref.replace('_', ' '))
                                    SummaryRow("In Discover", if (visibility == "PUBLIC" && discoveryEnabled) "Enabled" else "Hidden")
                                    if (bio.isNotBlank()) {
                                        SummaryRow("Bio", bio.trim())
                                    }
                                    Text(
                                        text = "Emails, phone numbers, and birth dates are never exposed in public profiles.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldPulse
                                    )
                                }
                            }
                        }
                    }

                    if (validationError != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        VyoraErrorState(message = validationError!!)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (step > 0) {
                            OutlinedButton(
                                onClick = {
                                    validationError = null
                                    step--
                                },
                                modifier = Modifier
                                    .height(52.dp)
                                    .weight(1f)
                                    .testTag("wizard_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Back")
                            }
                        }

                        if (step < totalSteps - 1) {
                            VyoraPrimaryButton(
                                text = "Continue",
                                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                onClick = {
                                    when (step) {
                                        0 -> {
                                            val nameOk = displayName.trim().length >= 2
                                            val handleCheck = AuthValidation.validateUsername(username)
                                            when {
                                                !nameOk -> validationError = "Enter a display name (at least 2 characters)."
                                                !handleCheck.isValid -> validationError = handleCheck.error
                                                usernameStatus is UsernameCheckState.Taken -> validationError = "That username is already taken."
                                                usernameStatus is UsernameCheckState.Checking -> validationError = "Checking username availability..."
                                                else -> {
                                                    validationError = null
                                                    step++
                                                }
                                            }
                                        }
                                        2 -> {
                                            if (selectedInterests.isEmpty()) {
                                                validationError = "Pick at least one interest to personalize VYORA."
                                            } else {
                                                validationError = null
                                                step++
                                            }
                                        }
                                        else -> {
                                            validationError = null
                                            step++
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("wizard_next_button")
                            )
                        } else {
                            VyoraPrimaryButton(
                                text = "Confirm & Enter VYORA",
                                icon = Icons.Rounded.CheckCircle,
                                loading = isSaving,
                                onClick = {
                                    validationError = null
                                    onSave(
                                        AuthValidation.normalizeUsername(username),
                                        displayName.trim(),
                                        selectedArchetype,
                                        bio.trim(),
                                        pickedPhotoUri?.toString()?.take(500),
                                        selectedAvatarId,
                                        selectedThemeId,
                                        selectedInterests.toList(),
                                        visibility,
                                        friendPref,
                                        visibility == "PUBLIC" && discoveryEnabled
                                    )
                                },
                                modifier = Modifier
                                    .weight(1.6f)
                                    .testTag("complete_profile_setup_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsernameStatusRow(status: UsernameCheckState) {
    when (status) {
        UsernameCheckState.Idle -> Unit
        UsernameCheckState.Checking -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = CyanHighlight)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Checking username availability...", style = MaterialTheme.typography.bodySmall, color = CyanHighlight)
        }
        is UsernameCheckState.Available -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("@${status.username} is available!", style = MaterialTheme.typography.bodySmall, color = EmeraldPulse)
        }
        is UsernameCheckState.Taken -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("@${status.username} is already taken.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        is UsernameCheckState.Invalid -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = AmberFlare, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(status.message, style = MaterialTheme.typography.bodySmall, color = AmberFlare)
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(0.6f)
        )
    }
}
