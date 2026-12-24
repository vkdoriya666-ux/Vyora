package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.model.MysteryCase
import com.example.data.model.MysteryGameplayEngine
import com.example.data.model.MysteryProgress
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraPrimaryButton
import com.example.ui.theme.AmberFlare
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.VipGold

@Composable
fun MysteryCasePlayScreen(
    mysteryCase: MysteryCase,
    savedProgress: MysteryProgress?,
    onSaveProgress: (caseId: String, discoveredClues: List<Long>, selectedHypothesis: String, attempts: Long, status: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val clues = remember(mysteryCase) { MysteryGameplayEngine.buildClues(mysteryCase) }
    val hypotheses = remember(mysteryCase) { MysteryGameplayEngine.buildHypotheses(mysteryCase) }

    val discovered = remember(mysteryCase.id) { mutableStateListOf<Long>() }
    var selectedHypothesis by remember(mysteryCase.id) { mutableStateOf("") }
    var attempts by remember(mysteryCase.id) { mutableLongStateOf(0L) }
    var solved by remember(mysteryCase.id) { mutableStateOf(false) }
    var feedback by remember(mysteryCase.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(savedProgress) {
        if (savedProgress != null) {
            discovered.clear()
            discovered.addAll(savedProgress.discoveredClues)
            selectedHypothesis = savedProgress.selectedHypothesis
            attempts = savedProgress.attempts
            solved = savedProgress.status == "SOLVED"
        }
    }

    val progressFraction = if (clues.isEmpty()) 0f else discovered.size.toFloat() / clues.size.toFloat()
    val allCluesFound = discovered.size >= clues.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_vyora_mystery_portal),
                    contentDescription = mysteryCase.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(MidnightVoid.copy(alpha = 0.4f), MidnightVoid.copy(alpha = 0.92f))
                            )
                        )
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .padding(12.dp)
                        .testTag("mystery_play_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VyoraBadge(label = mysteryCase.difficulty, color = ElectricViolet)
                        VyoraBadge(label = "+${mysteryCase.rewardXp} XP", color = VipGold)
                        if (solved) VyoraBadge(label = "SOLVED", color = EmeraldPulse)
                    }
                    Text(mysteryCase.title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                }
            }
        }

        item {
            VyoraGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Text("Case Briefing", style = MaterialTheme.typography.titleMedium, color = CyanHighlight)
                Spacer(modifier = Modifier.height(6.dp))
                Text(mysteryCase.synopsis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Clues Investigated", style = MaterialTheme.typography.labelMedium)
                    Text("${discovered.size} / ${clues.size}", style = MaterialTheme.typography.labelMedium, color = CyanHighlight)
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = if (solved) EmeraldPulse else CyanHighlight,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            }
        }

        item {
            Text(
                "Evidence Board — Tap each sealed clue to investigate",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        items(clues, key = { it.index }) { clue ->
            val unlocked = clue.index in discovered
            VyoraGlassCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .testTag("mystery_clue_${clue.index}"),
                borderColor = if (unlocked) CyanHighlight.copy(alpha = 0.6f) else ElectricViolet.copy(alpha = 0.35f),
                onClick = if (!unlocked) {
                    {
                        discovered.add(clue.index)
                        onSaveProgress(mysteryCase.id, discovered.toList(), selectedHypothesis, attempts, if (solved) "SOLVED" else "IN_PROGRESS")
                    }
                } else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (unlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (unlocked) CyanHighlight else VipGold
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (unlocked) clue.title else "Sealed Evidence #${clue.index + 1}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Text(
                            text = if (unlocked) clue.detail else "Tap to scan and reveal this clue.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            VyoraGlassCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
                borderColor = if (solved) EmeraldPulse.copy(alpha = 0.7f) else VipGold.copy(alpha = 0.45f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (solved) Icons.Rounded.CheckCircle else Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = if (solved) EmeraldPulse else VipGold
                    )
                    Text(
                        text = if (solved) "Case Solved!" else "Final Deduction",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (solved) EmeraldPulse else Color.White
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (solved) {
                        "Your deduction matched the station logs in $attempts attempt(s). Your solved status is saved to your profile."
                    } else if (!allCluesFound) {
                        "Investigate all ${clues.size} clues above to unlock your final deduction."
                    } else {
                        "Based on the evidence, select the most accurate conclusion:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (allCluesFound && !solved) {
                    Spacer(modifier = Modifier.height(10.dp))
                    hypotheses.forEach { hyp ->
                        val picked = selectedHypothesis == hyp.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (picked) ElectricViolet.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.04f))
                                .border(
                                    1.dp,
                                    if (picked) CyanHighlight else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedHypothesis = hyp.id }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = if (picked) CyanHighlight else Color.White.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(hyp.label, style = MaterialTheme.typography.bodySmall, color = Color.White)
                        }
                    }

                    feedback?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = AmberFlare)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    VyoraPrimaryButton(
                        text = "Submit Deduction",
                        enabled = selectedHypothesis.isNotBlank(),
                        onClick = {
                            attempts += 1L
                            val choice = hypotheses.firstOrNull { it.id == selectedHypothesis }
                            if (choice?.isCorrect == true) {
                                solved = true
                                feedback = null
                                onSaveProgress(mysteryCase.id, discovered.toList(), selectedHypothesis, attempts, "SOLVED")
                            } else {
                                feedback = "That conclusion doesn't match the harmonic seal & timestamp clues. Try again!"
                                onSaveProgress(mysteryCase.id, discovered.toList(), selectedHypothesis, attempts, "IN_PROGRESS")
                            }
                        },
                        modifier = Modifier.testTag("mystery_submit_deduction_button")
                    )
                }
            }
        }
    }
}
