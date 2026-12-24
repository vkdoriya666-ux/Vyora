package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MiniGameScore
import com.example.data.model.MysteryGameplayEngine
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraPrimaryButton
import com.example.ui.components.VyoraStatTile
import com.example.ui.theme.AmberFlare
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.VipGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlin.math.hypot
import kotlin.random.Random

private data class GameOrb(
    val id: Long,
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color,
    val points: Long,
    val isHazard: Boolean
)

@Composable
fun PortalMiniGameScreen(
    worldId: String,
    worldTitle: String,
    currentUserName: String,
    leaderboardFlow: Flow<List<MiniGameScore>>,
    onSaveScore: (displayName: String, worldId: String, score: Long, durationSeconds: Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val leaderboard by leaderboardFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    var running by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var score by remember { mutableLongStateOf(0L) }
    var streak by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(25) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var nextOrbId by remember { mutableLongStateOf(1L) }
    val orbs = remember { mutableStateListOf<GameOrb>() }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        val rng = Random(System.currentTimeMillis())
        orbs.clear()
        var tick = 0
        while (running && timeLeft > 0) {
            delay(100L)
            tick++
            if (tick % 10 == 0) {
                timeLeft = (timeLeft - 1).coerceAtLeast(0)
            }
            if (tick % 6 == 0 && orbs.size < 7) {
                val isHazard = rng.nextFloat() < 0.22f
                val isGold = !isHazard && rng.nextFloat() < 0.20f
                val r = if (isGold) 30f else 36f
                orbs.add(
                    GameOrb(
                        id = nextOrbId++,
                        x = 0.12f + rng.nextFloat() * 0.76f,
                        y = 0.14f + rng.nextFloat() * 0.72f,
                        radius = r,
                        color = when {
                            isHazard -> Color(0xFFEF4444)
                            isGold -> VipGold
                            rng.nextBoolean() -> CyanHighlight
                            else -> ElectricViolet
                        },
                        points = when {
                            isHazard -> -25L
                            isGold -> 30L
                            else -> 15L
                        },
                        isHazard = isHazard
                    )
                )
                if (orbs.size > 6) orbs.removeAt(0)
            }
        }
        if (timeLeft == 0) {
            running = false
            finished = true
            onSaveScore(currentUserName, worldId, score, 25L)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("minigame_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column {
                    Text("Cosmic Orb Surge", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text(worldTitle, style = MaterialTheme.typography.labelSmall, color = CyanHighlight)
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VyoraStatTile("Score", "$score", CyanHighlight, Modifier.weight(1f))
                VyoraStatTile("Streak", "${streak}x", VipGold, Modifier.weight(1f))
                VyoraStatTile("Time", "${timeLeft}s", if (timeLeft <= 5 && running) AmberFlare else EmeraldPulse, Modifier.weight(1f))
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.5.dp, CyanHighlight.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                    .background(
                        Brush.radialGradient(listOf(ElectricViolet.copy(alpha = 0.25f), MidnightVoid))
                    )
                    .onSizeChanged { canvasSize = it }
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("minigame_canvas")
                        .pointerInput(running) {
                            detectTapGestures { tap ->
                                if (!running) return@detectTapGestures
                                val hitIdx = orbs.indexOfLast { orb ->
                                    val ox = orb.x * size.width
                                    val oy = orb.y * size.height
                                    hypot(tap.x - ox, tap.y - oy) <= orb.radius * 1.45f
                                }
                                if (hitIdx >= 0) {
                                    val orb = orbs.removeAt(hitIdx)
                                    if (orb.isHazard) {
                                        streak = 0
                                        score = (score + orb.points).coerceAtLeast(0L)
                                    } else {
                                        streak += 1
                                        val mult = MysteryGameplayEngine.calculateComboBonus(streak)
                                        score += orb.points * mult
                                    }
                                }
                            }
                        }
                ) {
                    orbs.forEach { orb ->
                        val c = Offset(orb.x * size.width, orb.y * size.height)
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(orb.color.copy(alpha = 0.55f), Color.Transparent),
                                center = c,
                                radius = orb.radius * 1.9f
                            ),
                            center = c,
                            radius = orb.radius * 1.9f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color.White, orb.color),
                                center = Offset(c.x - orb.radius * 0.25f, c.y - orb.radius * 0.25f),
                                radius = orb.radius * 1.2f
                            ),
                            center = c,
                            radius = orb.radius
                        )
                    }
                }

                if (!running) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (finished) "Round Complete! Score: $score" else "Tap glowing orbs • Avoid red hazards",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        VyoraPrimaryButton(
                            text = if (finished) "Play Again" else "Start 25s Round",
                            icon = if (finished) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                            onClick = {
                                score = 0L
                                streak = 0
                                timeLeft = 25
                                finished = false
                                running = true
                            },
                            modifier = Modifier.testTag("minigame_start_button")
                        )
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = VipGold)
                Text("Portal Leaderboard (${leaderboard.size})", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
        }

        if (leaderboard.isEmpty()) {
            item {
                VyoraGlassCard {
                    Text("No scores recorded yet. Play a round to claim #1!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            itemsIndexed(leaderboard.take(10), key = { _, s -> s.id }) { idx, entry ->
                VyoraGlassCard(borderColor = if (idx == 0) VipGold.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            VyoraBadge(label = "#${idx + 1}", color = if (idx == 0) VipGold else CyanHighlight)
                            Text(entry.displayName, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                        Text("${entry.score} pts", style = MaterialTheme.typography.titleSmall, color = EmeraldPulse)
                    }
                }
            }
        }
    }
}
