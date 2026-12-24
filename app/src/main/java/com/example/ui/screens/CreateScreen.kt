package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UiState
import com.example.data.model.AiBlueprintResult
import com.example.data.model.AiCreation
import com.example.data.model.CreatorItem
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraCreatorCard
import com.example.ui.components.VyoraEmptyState
import com.example.ui.components.VyoraErrorState
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraLoadingState
import com.example.ui.components.VyoraPrimaryButton
import com.example.ui.components.VyoraSecondaryButton
import com.example.ui.components.VyoraSectionHeader
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.MidnightVoid
import com.example.viewmodel.AiGenState

private data class StudioBlueprintOption(
    val type: String,
    val label: String,
    val placeholder: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateScreen(
    aiState: AiGenState,
    myCreationsState: UiState<List<AiCreation>>,
    myCreatorItemsState: UiState<List<CreatorItem>>,
    isBusy: Boolean,
    onGenerateAi: (creationType: String, prompt: String) -> Unit,
    onSaveAiBlueprint: (creationType: String, prompt: String, blueprint: AiBlueprintResult, publishWorld: Boolean) -> Unit,
    onResetAi: () -> Unit,
    onSubmitCreatorItem: (title: String, category: String, description: String, priceCredits: Long) -> Unit
) {
    val studios = listOf(
        StudioBlueprintOption("WORLD", "AI World", "A floating glass observatory powered by aurora tides"),
        StudioBlueprintOption("CHARACTER", "Character Forge", "A calm cybernetic cartographer who guides explorers"),
        StudioBlueprintOption("STORY", "Story Creator", "A signal arrives from an abandoned ring station"),
        StudioBlueprintOption("HOME", "Virtual Home", "A minimalist orbital penthouse with hologram gardens"),
        StudioBlueprintOption("MISSION", "Mission Creator", "Restore three solar relays before the ion storm hits"),
        StudioBlueprintOption("MINIGAME", "Mini-Game", "Zero-gravity relay race with magnetic grapple pads")
    )

    var selectedStudio by remember { mutableStateOf(studios.first()) }
    var prompt by remember { mutableStateOf("") }
    var studioMode by remember { mutableStateOf(false) }

    var itemTitle by remember { mutableStateOf("") }
    var itemCategory by remember { mutableStateOf("Wearable") }
    var itemDesc by remember { mutableStateOf("") }
    var itemPrice by remember { mutableStateOf("100") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text("Create Studio", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "AI World Architect, Character Forge, Homes, Stories & Creator Studio",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(listOf(ElectricViolet.copy(alpha = 0.7f), CyanHighlight.copy(alpha = 0.55f))),
                        shape = RoundedCornerShape(22.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_vyora_create_studio),
                    contentDescription = "AI World Creation Studio artwork",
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    VyoraBadge(
                        label = if (studioMode) "CREATOR STUDIO" else "AI ARCHITECT FORGE",
                        color = CyanHighlight
                    )
                    Column {
                        Text(
                            text = if (studioMode) "Design Wearables & Artifacts" else "Build Living Worlds with AI",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = if (studioMode) "Submit collectibles for moderator review & marketplace launch" else "Generate worlds, characters, stories, homes & quests in real time",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = !studioMode,
                    onClick = { studioMode = false },
                    label = { Text("AI Studios") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                        selectedLabelColor = CyanHighlight
                    )
                )
                FilterChip(
                    selected = studioMode,
                    onClick = { studioMode = true },
                    label = { Text("Creator Studio") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue.copy(alpha = 0.35f),
                        selectedLabelColor = CyanHighlight
                    )
                )
            }
        }

        if (!studioMode) {
            item {
                VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VyoraBadge(label = "FIREBASE AI LOGIC", color = CyanHighlight)
                        VyoraBadge(label = "GEMINI STREAM", color = ElectricViolet)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Choose Your Forge", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        studios.forEach { option ->
                            FilterChip(
                                selected = selectedStudio.type == option.type,
                                onClick = { selectedStudio = option },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricViolet.copy(alpha = 0.34f),
                                    selectedLabelColor = CyanHighlight
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it.take(1000) },
                        label = { Text("Describe your ${selectedStudio.label} concept...") },
                        placeholder = { Text("e.g., ${selectedStudio.placeholder}") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_prompt_input"),
                        colors = vyoraTextFieldColors()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    VyoraPrimaryButton(
                        text = "Generate with Gemini",
                        icon = Icons.Rounded.AutoAwesome,
                        loading = aiState is AiGenState.Streaming,
                        onClick = { onGenerateAi(selectedStudio.type, prompt) },
                        modifier = Modifier.testTag("ai_generate_button")
                    )
                }
            }

            when (aiState) {
                is AiGenState.Idle -> Unit
                is AiGenState.Streaming -> item {
                    VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                        VyoraBadge(label = "STREAMING BLUEPRINT", color = CyanHighlight)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = aiState.rawPreview.ifBlank { "Generating your concept..." },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is AiGenState.Error -> item {
                    VyoraErrorState(
                        message = aiState.message,
                        onRetry = { onGenerateAi(selectedStudio.type, prompt) }
                    )
                }
                is AiGenState.Ready -> item {
                    val bp = aiState.result
                    VyoraGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = CyanHighlight.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VyoraBadge(label = bp.theme, color = CyanHighlight)
                            VyoraBadge(label = bp.modelName, color = EmeraldPulse)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(bp.title, style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            bp.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (bp.details.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                bp.details,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        VyoraPrimaryButton(
                            text = if (selectedStudio.type == "WORLD") "Save & Publish World" else "Save Blueprint",
                            icon = if (selectedStudio.type == "WORLD") Icons.Rounded.Public else Icons.Rounded.CheckCircle,
                            loading = isBusy,
                            onClick = {
                                onSaveAiBlueprint(
                                    selectedStudio.type,
                                    prompt,
                                    bp,
                                    selectedStudio.type == "WORLD"
                                )
                                onResetAi()
                            },
                            modifier = Modifier.testTag("save_ai_blueprint_button")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        VyoraSecondaryButton(
                            text = "Clear Draft",
                            onClick = onResetAi,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                VyoraSectionHeader(
                    title = "My AI Creations",
                    subtitle = "Your private saved blueprints"
                )
            }
            when (myCreationsState) {
                is UiState.Loading -> item { VyoraLoadingState("Loading blueprints...") }
                is UiState.Error -> item { VyoraErrorState(myCreationsState.message) }
                is UiState.Success -> {
                    if (myCreationsState.data.isEmpty()) {
                        item {
                            VyoraEmptyState(
                                title = "No Saved Blueprints",
                                subtitle = "Generate a world, companion, story, home, mission, or mini-game above.",
                                icon = Icons.Rounded.AutoAwesome
                            )
                        }
                    } else {
                        items(myCreationsState.data, key = { it.id }) { creation ->
                            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    VyoraBadge(label = creation.creationType, color = ElectricViolet)
                                    Text(
                                        creation.modelName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanHighlight
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(creation.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    creation.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item {
                VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                    VyoraBadge(label = "MODERATOR REVIEW REQUIRED", color = ElectricBlue)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Submit Digital Item", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = itemTitle,
                        onValueChange = { itemTitle = it.take(80) },
                        label = { Text("Item Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = itemCategory,
                        onValueChange = { itemCategory = it.take(40) },
                        label = { Text("Category (Wearable, Furniture, World Pack)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = itemPrice,
                        onValueChange = { itemPrice = it.filter(Char::isDigit).take(6) },
                        label = { Text("Price (Credits)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = itemDesc,
                        onValueChange = { itemDesc = it.take(500) },
                        label = { Text("Description") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = vyoraTextFieldColors()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    VyoraPrimaryButton(
                        text = "Submit for Approval",
                        icon = Icons.Rounded.DesignServices,
                        loading = isBusy,
                        enabled = itemTitle.trim().length >= 2 && itemDesc.trim().length >= 4,
                        onClick = {
                            onSubmitCreatorItem(
                                itemTitle,
                                itemCategory,
                                itemDesc,
                                itemPrice.toLongOrNull() ?: 0L
                            )
                            itemTitle = ""
                            itemDesc = ""
                        }
                    )
                }
            }

            item {
                VyoraSectionHeader(
                    title = "My Submissions",
                    subtitle = "Track moderation approval status"
                )
            }
            when (myCreatorItemsState) {
                is UiState.Loading -> item { VyoraLoadingState() }
                is UiState.Error -> item { VyoraErrorState(myCreatorItemsState.message) }
                is UiState.Success -> {
                    if (myCreatorItemsState.data.isEmpty()) {
                        item {
                            VyoraEmptyState(
                                title = "No Creator Submissions",
                                subtitle = "Submit a wearable, furniture item, or world pack above for review."
                            )
                        }
                    } else {
                        items(myCreatorItemsState.data, key = { it.id }) { item ->
                            VyoraCreatorCard(item = item)
                        }
                    }
                }
            }
        }
    }
}
