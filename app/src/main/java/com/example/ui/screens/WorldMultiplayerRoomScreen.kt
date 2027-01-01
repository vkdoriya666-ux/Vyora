package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UniversePortalItem
import com.example.data.model.WorldPosition
import com.example.ui.components.VyoraBadge
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.VipGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val WORLD_EMOTES = listOf("👋", "🔥", "✨", "🚀", "💜", "🎯")

private data class WorldStar(val x: Float, val y: Float, val radius: Float, val alpha: Float)

@Composable
fun WorldMultiplayerRoomScreen(
    portal: UniversePortalItem,
    worldId: String,
    currentUserId: String,
    currentUserName: String,
    currentArchetype: String,
    positionsFlow: Flow<List<WorldPosition>>,
    onSyncPosition: (x: Float, y: Float, accentHex: String, emote: String) -> Unit,
    onLeavePosition: () -> Unit,
    onPlayMiniGame: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        onLeavePosition()
        onBack()
    }

    val remotePositions by positionsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val accentColor = portal.zone.accentColor
    val accentHex = remember(portal.zone) {
        when (portal.zone.id) {
            "mystery" -> "#8B5CF6"
            "multiplayer" -> "#F59E0B"
            "ai_creation" -> "#22D3EE"
            "virtual_life" -> "#34D399"
            "creator" -> "#F5C451"
            "events" -> "#F472B6"
            else -> "#4F7DFF"
        }
    }

    val latestOnSyncPosition by rememberUpdatedState(onSyncPosition)
    val latestOnLeavePosition by rememberUpdatedState(onLeavePosition)
    var localX by remember(worldId) { mutableFloatStateOf(0.5f) }
    var localY by remember(worldId) { mutableFloatStateOf(0.62f) }
    var targetX by remember(worldId) { mutableFloatStateOf(0.5f) }
    var targetY by remember(worldId) { mutableFloatStateOf(0.62f) }
    var activeEmote by remember(worldId) { mutableStateOf("") }
    var emoteExpiresAtMs by remember(worldId) { mutableLongStateOf(0L) }
    var lastSyncMs by remember(worldId) { mutableLongStateOf(0L) }

    val stars = remember(worldId) {
        val rng = Random(worldId.hashCode())
        List(70) {
            WorldStar(
                x = rng.nextFloat(),
                y = rng.nextFloat() * 0.55f,
                radius = 1f + rng.nextFloat() * 2.2f,
                alpha = 0.25f + rng.nextFloat() * 0.6f
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "world_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )

    // Initial presence registration & cleanup
    LaunchedEffect(worldId) {
        latestOnSyncPosition(localX, localY, accentHex, "")
    }
    DisposableEffect(worldId) {
        onDispose { latestOnLeavePosition() }
    }

    // Smooth avatar movement & throttled real-time coordinate sync
    LaunchedEffect(worldId) {
        while (true) {
            delay(33L)
            val dx = targetX - localX
            val dy = targetY - localY
            val moved = kotlin.math.abs(dx) > 0.002f || kotlin.math.abs(dy) > 0.002f
            if (moved) {
                localX = (localX + dx * 0.16f).coerceIn(0.06f, 0.94f)
                localY = (localY + dy * 0.16f).coerceIn(0.18f, 0.90f)
            }
            val now = System.currentTimeMillis()
            if (activeEmote.isNotEmpty() && now > emoteExpiresAtMs) {
                activeEmote = ""
                latestOnSyncPosition(localX, localY, accentHex, "")
                lastSyncMs = now
            } else if (moved && now - lastSyncMs >= 260L) {
                latestOnSyncPosition(localX, localY, accentHex, activeEmote)
                lastSyncMs = now
            }
        }
    }

    val otherPlayers = remember(remotePositions, currentUserId) {
        remotePositions.filter { it.userId != currentUserId }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightVoid)
    ) {
        // HUD Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface.copy(alpha = 0.92f))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = {
                        onLeavePosition()
                        onBack()
                    },
                    modifier = Modifier.testTag("world_room_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Leave room", tint = Color.White)
                }
                Column {
                    Text(portal.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(14.dp))
                        Text(
                            "${otherPlayers.size + 1} Live • Tap floor to move",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPulse
                        )
                    }
                }
            }
            IconButton(
                onClick = onPlayMiniGame,
                modifier = Modifier.testTag("world_room_minigame_button")
            ) {
                Icon(Icons.Rounded.SportsEsports, contentDescription = "Play Cosmic Orb Surge", tint = VipGold)
            }
        }

        // Interactive 2.5D World Stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        targetX = (offset.x / size.width.toFloat()).coerceIn(0.06f, 0.94f)
                        targetY = (offset.y / size.height.toFloat()).coerceIn(0.22f, 0.90f)
                        onSyncPosition(targetX, targetY, accentHex, activeEmote)
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        targetX = (change.position.x / size.width.toFloat()).coerceIn(0.06f, 0.94f)
                        targetY = (change.position.y / size.height.toFloat()).coerceIn(0.22f, 0.90f)
                    }
                }
                .testTag("world_room_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val horizonY = h * 0.24f

                // Sky nebula gradient
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF060611), Color(0xFF130F2D), Color(0xFF0B1428)),
                        startY = 0f,
                        endY = horizonY + 80f
                    )
                )

                // Twinkling stars
                stars.forEachIndexed { idx, s ->
                    val tw = 0.7f + 0.3f * sin(pulse + idx * 0.9f)
                    drawCircle(
                        color = Color.White.copy(alpha = (s.alpha * tw).coerceIn(0.1f, 0.95f)),
                        radius = s.radius,
                        center = Offset(s.x * w, s.y * horizonY * 1.8f)
                    )
                }

                // Glowing horizon portal landmark
                val portalCenter = Offset(w * 0.5f, horizonY + 14f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accentColor.copy(alpha = 0.55f), ElectricViolet.copy(alpha = 0.18f), Color.Transparent),
                        center = portalCenter,
                        radius = w * 0.34f
                    ),
                    radius = w * 0.34f,
                    center = portalCenter
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.65f + 0.2f * cos(pulse)),
                    radius = 52f,
                    center = portalCenter,
                    style = Stroke(width = 4f)
                )

                // 2.5D perspective floor grid
                val rows = 10
                for (r in 0..rows) {
                    val t = r.toFloat() / rows
                    val y = horizonY + (h - horizonY) * (t * t)
                    drawLine(
                        color = accentColor.copy(alpha = 0.08f + t * 0.22f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.5f
                    )
                }
                val cols = 10
                for (c in 0..cols) {
                    val norm = (c.toFloat() / cols) * 2f - 1f
                    drawLine(
                        color = ElectricBlue.copy(alpha = 0.16f),
                        start = Offset(w * 0.5f + norm * w * 0.12f, horizonY),
                        end = Offset(w * 0.5f + norm * w * 0.95f, h),
                        strokeWidth = 1.5f
                    )
                }

                // Target marker ring
                val tx = targetX * w
                val ty = targetY * h
                drawCircle(
                    color = CyanHighlight.copy(alpha = 0.4f + 0.2f * sin(pulse * 2f)),
                    radius = 18f + 6f * sin(pulse * 2f),
                    center = Offset(tx, ty),
                    style = Stroke(width = 2f)
                )

                // Draw other live players
                otherPlayers.forEach { p ->
                    val px = (p.x.toFloat().coerceIn(0.05f, 0.95f)) * w
                    val py = (p.y.toFloat().coerceIn(0.18f, 0.92f)) * h
                    val scale = 0.72f + (p.y.toFloat() * 0.45f)
                    val pColor = runCatching {
                        Color(android.graphics.Color.parseColor(p.accentHex.ifBlank { "#8B5CF6" }))
                    }.getOrDefault(ElectricViolet)
                    // Floor shadow
                    drawOval(
                        color = Color.Black.copy(alpha = 0.45f),
                        topLeft = Offset(px - 18f * scale, py + 8f * scale),
                        size = androidx.compose.ui.geometry.Size(36f * scale, 12f * scale)
                    )
                    // Glowing body orb
                    drawCircle(
                        color = pColor.copy(alpha = 0.35f),
                        radius = 28f * scale,
                        center = Offset(px, py - 10f * scale)
                    )
                    drawCircle(
                        color = pColor,
                        radius = 18f * scale,
                        center = Offset(px, py - 10f * scale)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 7f * scale,
                        center = Offset(px, py - 32f * scale)
                    )
                }

                // Draw local player
                val lx = localX * w
                val ly = localY * h
                val lScale = 0.78f + (localY * 0.45f)
                drawOval(
                    color = CyanHighlight.copy(alpha = 0.32f),
                    topLeft = Offset(lx - 26f * lScale, ly + 8f * lScale),
                    size = androidx.compose.ui.geometry.Size(52f * lScale, 16f * lScale)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(CyanHighlight.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(lx, ly - 10f * lScale),
                        radius = 40f * lScale
                    ),
                    radius = 40f * lScale,
                    center = Offset(lx, ly - 10f * lScale)
                )
                drawCircle(
                    color = CyanHighlight,
                    radius = 20f * lScale,
                    center = Offset(lx, ly - 10f * lScale)
                )
                drawCircle(
                    color = VipGold,
                    radius = 8.5f * lScale,
                    center = Offset(lx, ly - 35f * lScale)
                )
            }

            // Floating player name labels & emotes positioned via BoxWithConstraints
            androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val boxW = maxWidth
                val boxH = maxHeight
                // Remote player tags
                otherPlayers.forEach { p ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(
                            start = (boxW * p.x.toFloat().coerceIn(0.08f, 0.86f) - 28.dp).coerceAtLeast(4.dp),
                            top = (boxH * p.y.toFloat().coerceIn(0.18f, 0.88f) - 56.dp).coerceAtLeast(8.dp)
                        )
                    ) {
                        if (p.emote.isNotBlank()) {
                            Text(p.emote, fontSize = 18.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ObsidianSurface.copy(alpha = 0.85f))
                                .border(1.dp, ElectricViolet.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                p.displayName.take(12),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Local player tag
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(
                        start = (boxW * localX - 32.dp).coerceAtLeast(4.dp),
                        top = (boxH * localY - 62.dp).coerceAtLeast(8.dp)
                    )
                ) {
                    if (activeEmote.isNotBlank()) {
                        Text(activeEmote, fontSize = 22.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianSurface.copy(alpha = 0.9f))
                            .border(1.dp, CyanHighlight, RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "${currentUserName.take(10)} (You)",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanHighlight,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            // World Zone Badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                VyoraBadge(label = portal.zone.title, color = accentColor)
            }
        }

        // Bottom Emote Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface.copy(alpha = 0.95f))
                .border(1.dp, ElectricViolet.copy(alpha = 0.25f))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Emote:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            WORLD_EMOTES.forEach { em ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (activeEmote == em) CyanHighlight.copy(alpha = 0.28f) else MidnightVoid
                        )
                        .border(
                            1.dp,
                            if (activeEmote == em) CyanHighlight else Color.White.copy(alpha = 0.14f),
                            CircleShape
                        )
                        .clickable {
                            activeEmote = em
                            emoteExpiresAtMs = System.currentTimeMillis() + 4000L
                            onSyncPosition(localX, localY, accentHex, em)
                        }
                        .testTag("world_emote_${WORLD_EMOTES.indexOf(em)}")
                ) {
                    Text(em, fontSize = 20.sp)
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
    }
}
