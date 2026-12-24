package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UiState
import com.example.data.model.AiCharacter
import com.example.data.model.CreatorWorld
import com.example.data.model.Friendship
import com.example.data.model.LiveEvent
import com.example.data.model.Mission
import com.example.data.model.MysteryCase
import com.example.data.model.UniverseMapMath
import com.example.data.model.UniversePortalItem
import com.example.data.model.UniverseZone
import com.example.data.model.UserProfile
import com.example.data.model.VirtualWorld
import com.example.data.model.WorldFavorite
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraEmptyState
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraPrimaryButton
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.VipGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

fun drawableForZone(zone: UniverseZone): Int = when (zone) {
    UniverseZone.SOCIAL_GALAXY -> R.drawable.img_vyora_universe_hero
    UniverseZone.MYSTERY_DIMENSION -> R.drawable.img_vyora_mystery_portal
    UniverseZone.MULTIPLAYER_ARENA -> R.drawable.img_vyora_world_cyber
    UniverseZone.AI_CREATION_GALAXY -> R.drawable.img_vyora_companion_orb
    UniverseZone.VIRTUAL_LIFE_CITY -> R.drawable.img_vyora_virtual_life
    UniverseZone.CREATOR_GALAXY -> R.drawable.img_vyora_create_studio
    UniverseZone.LIVE_EVENT_GALAXY -> R.drawable.img_vyora_onboarding_nexus
}

private data class StarPoint(
    val x: Float,
    val y: Float,
    val size: Float,
    val phase: Float,
    val color: Color
)

fun buildUniversePortals(
    publicWorlds: List<VirtualWorld>,
    myWorlds: List<VirtualWorld>,
    creatorWorlds: List<CreatorWorld>,
    mysteries: List<MysteryCase>,
    missions: List<Mission>,
    events: List<LiveEvent>,
    characters: List<AiCharacter>,
    profileLookup: Map<String, UserProfile>
): List<UniversePortalItem> {
    val mergedWorlds = (publicWorlds + myWorlds).distinctBy { it.id }
        .filter { it.portalVisible && it.status != "SUSPENDED" && it.approvalStatus != "REJECTED" }

    val worldItems = mergedWorlds.map { w ->
        val creator = profileLookup[w.ownerId]
        UniversePortalItem(
            id = "world_${w.id}",
            title = w.title.ifBlank { "Untitled World" },
            subtitle = w.theme.ifBlank { w.atmosphere.ifBlank { "Interactive Portal" } },
            description = w.description,
            zone = UniverseZone.fromId(w.category),
            portalKind = "WORLD",
            creatorId = w.ownerId,
            creatorLabel = creator?.displayName?.ifBlank { "@${creator.handle}" } ?: "Explorer",
            visibility = w.visibility,
            status = w.status,
            rules = w.rules,
            ageRating = w.ageRating,
            featured = w.featured,
            visitCount = w.visitCount,
            favoriteCount = w.favoriteCount,
            participantCount = w.participantCount,
            sourceWorld = w
        )
    }

    val creatorItems = creatorWorlds
        .filter { it.status == "APPROVED" || it.status == "LIVE" || it.status == "ACTIVE" }
        .map { cw ->
            val creator = profileLookup[cw.ownerId]
            UniversePortalItem(
                id = "creator_${cw.id}",
                title = cw.title.ifBlank { "Creator Realm" },
                subtitle = if (cw.priceCredits > 0L) "${cw.priceCredits} Credits • Creator Realm" else "Free Creator Realm",
                description = cw.description,
                zone = UniverseZone.fromId(cw.category),
                portalKind = "CREATOR_WORLD",
                creatorId = cw.ownerId,
                creatorLabel = creator?.displayName?.ifBlank { "@${creator.handle}" } ?: "Creator",
                visibility = cw.visibility,
                status = cw.status,
                rules = cw.rules,
                featured = cw.featured,
                visitCount = cw.visitCount,
                sourceCreatorWorld = cw
            )
        }

    val mysteryItems = mysteries.map { m ->
        UniversePortalItem(
            id = "mystery_${m.id}",
            title = m.title,
            subtitle = "${m.difficulty} • ${m.clueCount} clues",
            description = m.synopsis,
            zone = UniverseZone.MYSTERY_DIMENSION,
            portalKind = "MYSTERY",
            creatorLabel = "VYORA Investigations",
            status = m.status,
            sourceMystery = m
        )
    }

    val missionItems = missions.map { m ->
        UniversePortalItem(
            id = "mission_${m.id}",
            title = m.title,
            subtitle = "${m.difficulty} • +${m.rewardXp} XP",
            description = m.description,
            zone = UniverseZone.MULTIPLAYER_ARENA,
            portalKind = "MISSION",
            creatorId = m.ownerId,
            creatorLabel = "Arena Mission",
            status = m.status,
            sourceMission = m
        )
    }

    val eventItems = events.map { ev ->
        UniversePortalItem(
            id = "event_${ev.id}",
            title = ev.title,
            subtitle = "${ev.category} • ${ev.status}",
            description = ev.description,
            zone = UniverseZone.fromId(ev.portalZone),
            portalKind = "EVENT",
            creatorId = ev.hostId,
            creatorLabel = "Live Event Host",
            visibility = ev.visibility,
            status = ev.status,
            featured = ev.featured,
            participantCount = ev.participantCount,
            sourceEvent = ev
        )
    }

    val aiItems = characters.map { ch ->
        UniversePortalItem(
            id = "ai_${ch.id}",
            title = ch.name,
            subtitle = ch.archetype.ifBlank { "AI Companion Portal" },
            description = ch.personality.ifBlank { ch.greeting },
            zone = UniverseZone.AI_CREATION_GALAXY,
            portalKind = "AI_COMPANION",
            creatorId = ch.userId,
            creatorLabel = profileLookup[ch.userId]?.displayName?.ifBlank { "Creator" } ?: "AI Architect",
            visibility = ch.visibility,
            sourceCharacter = ch
        )
    }

    return worldItems + creatorItems + mysteryItems + missionItems + eventItems + aiItems
}

@Composable
fun LivingUniverseMapScreen(
    currentUserId: String,
    currentUserName: String,
    publicWorldsState: UiState<List<VirtualWorld>>,
    myWorldsState: UiState<List<VirtualWorld>>,
    creatorWorldsState: UiState<List<CreatorWorld>>,
    mysteriesState: UiState<List<MysteryCase>>,
    missionsState: UiState<List<Mission>>,
    eventsState: UiState<List<LiveEvent>>,
    charactersState: UiState<List<AiCharacter>>,
    publicProfilesState: UiState<List<UserProfile>>,
    friendshipsState: UiState<List<Friendship>>,
    favoritesState: UiState<List<WorldFavorite>>,
    onOpenPortalDetails: (UniversePortalItem) -> Unit,
    onOpenDiscovery: (UniverseZone?) -> Unit,
    onCreatePersonalWorld: (title: String, theme: String, category: String, description: String, rules: String, visibility: String) -> Unit,
    onInviteFriend: (recipientUid: String, senderName: String, worldTitle: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current

    val publicWorlds = (publicWorldsState as? UiState.Success)?.data.orEmpty()
    val myWorlds = (myWorldsState as? UiState.Success)?.data.orEmpty()
    val creatorWorlds = (creatorWorldsState as? UiState.Success)?.data.orEmpty()
    val mysteries = (mysteriesState as? UiState.Success)?.data.orEmpty()
    val missions = (missionsState as? UiState.Success)?.data.orEmpty()
    val events = (eventsState as? UiState.Success)?.data.orEmpty()
    val characters = (charactersState as? UiState.Success)?.data.orEmpty()
    val profiles = (publicProfilesState as? UiState.Success)?.data.orEmpty()
    val friendships = (friendshipsState as? UiState.Success)?.data.orEmpty()
    val favoriteIds = (favoritesState as? UiState.Success)?.data?.map { it.worldId }?.toSet().orEmpty()

    val profileLookup = remember(profiles) { profiles.associateBy { it.userId } }
    val allPortals = remember(publicWorlds, myWorlds, creatorWorlds, mysteries, missions, events, characters, profileLookup) {
        buildUniversePortals(publicWorlds, myWorlds, creatorWorlds, mysteries, missions, events, characters, profileLookup)
    }

    val personalWorld = remember(myWorlds) {
        myWorlds.firstOrNull { it.category == UniverseZone.VIRTUAL_LIFE_CITY.id } ?: myWorlds.firstOrNull()
    }

    val acceptedFriends = remember(friendships, currentUserId, profileLookup) {
        friendships.filter { it.status == "ACCEPTED" }.mapNotNull { fr ->
            val other = if (fr.requesterId == currentUserId) fr.recipientId else fr.requesterId
            profileLookup[other] ?: UserProfile(userId = other, displayName = "Explorer ${other.take(6)}", handle = other.take(6))
        }
    }

    var focusedZone by remember { mutableStateOf<UniverseZone?>(null) }
    var showPersonalPortalDialog by remember { mutableStateOf(false) }

    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val pulse = if (reducedMotion) {
        0.5f
    } else {
        val inf = rememberInfiniteTransition(label = "universe_map_pulse")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
            label = "shimmer"
        )
        v
    }

    val stars = remember {
        val rng = Random(4242)
        val palette = listOf(Color.White, CyanHighlight, ElectricViolet, ElectricBlue, VipGold)
        List(95) {
            StarPoint(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                size = 1.2f + rng.nextFloat() * 2.4f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                color = palette[rng.nextInt(palette.size)].copy(alpha = 0.45f + rng.nextFloat() * 0.45f)
            )
        }
    }

    fun focusOnZone(zone: UniverseZone?) {
        focusedZone = zone
        if (zone == null) {
            zoom = 1f
            panX = 0f
            panY = 0f
        } else if (canvasSize.width > 0 && canvasSize.height > 0) {
            val scale = min(canvasSize.width, canvasSize.height) * 0.44f
            val targetZoom = 1.38f
            zoom = targetZoom
            panX = UniverseMapMath.clampPan(-zone.mapX * scale * targetZoom, canvasSize.width.toFloat(), targetZoom)
            panY = UniverseMapMath.clampPan(-zone.mapY * scale * targetZoom - canvasSize.height * 0.12f, canvasSize.height.toFloat(), targetZoom)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightVoid)
            .onSizeChanged { canvasSize = it }
    ) {
        // Lightweight interactive space Canvas (touch pinch/pan + desktop mouse wheel + tap hit-testing)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("living_universe_canvas")
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val nextZoom = UniverseMapMath.clampZoom(zoom * gestureZoom)
                        zoom = nextZoom
                        panX = UniverseMapMath.clampPan(panX + pan.x, size.width.toFloat(), nextZoom)
                        panY = UniverseMapMath.clampPan(panY + pan.y, size.height.toFloat(), nextZoom)
                    }
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Scroll) {
                                val deltaY = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                                if (deltaY != 0f) {
                                    val factor = if (deltaY < 0f) 1.12f else 0.89f
                                    zoom = UniverseMapMath.clampZoom(zoom * factor)
                                    panX = UniverseMapMath.clampPan(panX, size.width.toFloat(), zoom)
                                    panY = UniverseMapMath.clampPan(panY, size.height.toFloat(), zoom)
                                }
                            }
                        }
                    }
                }
                .pointerInput(zoom, panX, panY) {
                    detectTapGestures { offset ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val radiusScale = min(size.width, size.height) * 0.44f
                        // Central personal portal hit-test
                        val wx = (offset.x - cx - panX) / zoom
                        val wy = (offset.y - cy - panY) / zoom
                        if (wx * wx + wy * wy <= 58f * 58f) {
                            showPersonalPortalDialog = true
                            return@detectTapGestures
                        }
                        val hit = UniverseMapMath.hitTestZone(
                            tapX = offset.x,
                            tapY = offset.y,
                            centerX = cx,
                            centerY = cy,
                            radiusScale = radiusScale,
                            panX = panX,
                            panY = panY,
                            zoom = zoom
                        )
                        focusOnZone(hit)
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val radiusScale = min(w, h) * 0.44f

            // Nebula deep-space wash
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricViolet.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(cx + panX * 0.2f - w * 0.18f, cy + panY * 0.2f - h * 0.16f),
                    radius = w * 0.7f
                ),
                center = Offset(cx + panX * 0.2f - w * 0.18f, cy + panY * 0.2f - h * 0.16f),
                radius = w * 0.7f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricBlue.copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(cx + panX * 0.15f + w * 0.24f, cy + panY * 0.15f + h * 0.20f),
                    radius = w * 0.65f
                ),
                center = Offset(cx + panX * 0.15f + w * 0.24f, cy + panY * 0.15f + h * 0.20f),
                radius = w * 0.65f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CyanHighlight.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(cx + panX * 0.1f, cy + panY * 0.1f - h * 0.28f),
                    radius = w * 0.55f
                ),
                center = Offset(cx + panX * 0.1f, cy + panY * 0.1f - h * 0.28f),
                radius = w * 0.55f
            )

            // Animated twinkling stars with gentle parallax
            stars.forEach { star ->
                val sx = (star.x * w + panX * 0.12f).mod(w)
                val sy = (star.y * h + panY * 0.12f).mod(h)
                val alphaFactor = if (reducedMotion) 0.7f else 0.45f + 0.55f * ((sin(pulse * 2f * PI.toFloat() + star.phase) + 1f) / 2f)
                drawCircle(
                    color = star.color.copy(alpha = star.color.alpha * alphaFactor),
                    radius = star.size,
                    center = Offset(sx, sy)
                )
            }

            // Orbital rings around center
            val origin = Offset(cx + panX, cy + panY)
            val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f)
            listOf(0.32f, 0.56f, 0.78f).forEach { factor ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = radiusScale * factor * zoom,
                    center = origin,
                    style = Stroke(width = 1.5f, pathEffect = dash)
                )
            }

            // Constellation connections from center to each galaxy zone
            UniverseZone.entries.forEach { zone ->
                val zx = origin.x + zone.mapX * radiusScale * zoom
                val zy = origin.y + zone.mapY * radiusScale * zoom
                val selected = focusedZone == zone
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(
                            CyanHighlight.copy(alpha = if (selected) 0.7f else 0.22f),
                            zone.accentColor.copy(alpha = if (selected) 0.85f else 0.30f)
                        )
                    ),
                    start = origin,
                    end = Offset(zx, zy),
                    strokeWidth = if (selected) 3.5f else 1.8f
                )
            }

            // Central Personal World Portal
            val homeR = (38f + pulse * 6f) * zoom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CyanHighlight.copy(alpha = 0.55f), ElectricViolet.copy(alpha = 0.2f), Color.Transparent),
                    center = origin,
                    radius = homeR * 2.1f
                ),
                center = origin,
                radius = homeR * 2.1f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, CyanHighlight, ElectricViolet),
                    center = Offset(origin.x - homeR * 0.2f, origin.y - homeR * 0.2f),
                    radius = homeR * 1.2f
                ),
                center = origin,
                radius = homeR
            )
            drawCircle(
                color = VipGold.copy(alpha = 0.8f),
                radius = homeR * 1.25f,
                center = origin,
                style = Stroke(width = 2.5f)
            )

            // 7 Interactive Universe Zone Planets + orbiting portal nodes
            UniverseZone.entries.forEach { zone ->
                val zCenter = Offset(
                    origin.x + zone.mapX * radiusScale * zoom,
                    origin.y + zone.mapY * radiusScale * zoom
                )
                val selected = focusedZone == zone
                val r = zone.planetRadius * zoom * (if (selected) 1.16f else 1f)
                val zonePortalCount = allPortals.count { it.zone == zone }

                // Outer glow aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            zone.accentColor.copy(alpha = if (selected) 0.55f else 0.32f),
                            Color.Transparent
                        ),
                        center = zCenter,
                        radius = r * (1.85f + pulse * 0.18f)
                    ),
                    center = zCenter,
                    radius = r * (1.85f + pulse * 0.18f)
                )

                // Planet sphere
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.9f),
                            zone.accentColor,
                            zone.accentColor.copy(alpha = 0.35f),
                            MidnightVoid
                        ),
                        center = Offset(zCenter.x - r * 0.28f, zCenter.y - r * 0.28f),
                        radius = r * 1.35f
                    ),
                    center = zCenter,
                    radius = r
                )

                // Planet ring
                drawCircle(
                    color = if (selected) Color.White.copy(alpha = 0.9f) else zone.accentColor.copy(alpha = 0.65f),
                    radius = r * 1.18f,
                    center = zCenter,
                    style = Stroke(width = if (selected) 3.5f else 1.8f)
                )

                // Floating portal count dots orbiting the planet (max 6 real nodes)
                val dots = zonePortalCount.coerceAtMost(6)
                for (i in 0 until dots) {
                    val angle = (2.0 * PI * i / dots.coerceAtLeast(1)) + (if (reducedMotion) 0.0 else pulse * 0.65)
                    val dx = zCenter.x + cos(angle).toFloat() * (r * 1.48f)
                    val dy = zCenter.y + sin(angle).toFloat() * (r * 1.48f)
                    drawCircle(
                        color = Color.White,
                        radius = (4.5f * zoom).coerceAtLeast(3f),
                        center = Offset(dx, dy)
                    )
                }
            }
        }

        // Top Floating Command Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = ObsidianSurface.copy(alpha = 0.85f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("universe_map_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "LIVING UNIVERSE",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "${allPortals.size} active portals • 7 zones",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanHighlight
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(shape = CircleShape, color = ObsidianSurface.copy(alpha = 0.85f)) {
                        IconButton(
                            onClick = { showPersonalPortalDialog = true },
                            modifier = Modifier.testTag("universe_personal_portal_button")
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = "Personal World Portal", tint = VipGold)
                        }
                    }
                    Surface(shape = CircleShape, color = ObsidianSurface.copy(alpha = 0.85f)) {
                        IconButton(
                            onClick = { onOpenDiscovery(focusedZone) },
                            modifier = Modifier.testTag("universe_discovery_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = "World Discovery", tint = CyanHighlight)
                        }
                    }
                }
            }

            // Accessible Zone Chips (direct keyboard/TalkBack/tap alternative to canvas planets)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = focusedZone == null,
                    onClick = { focusOnZone(null) },
                    label = { Text("All Zones") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = ObsidianSurface.copy(alpha = 0.8f),
                        selectedContainerColor = CyanHighlight.copy(alpha = 0.25f),
                        selectedLabelColor = CyanHighlight
                    )
                )
                UniverseZone.entries.forEach { zone ->
                    val count = allPortals.count { it.zone == zone }
                    FilterChip(
                        selected = focusedZone == zone,
                        onClick = { focusOnZone(zone) },
                        label = { Text("${zone.title} ($count)") },
                        modifier = Modifier.testTag("zone_chip_${zone.id.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ObsidianSurface.copy(alpha = 0.8f),
                            selectedContainerColor = zone.accentColor.copy(alpha = 0.30f),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Camera Zoom & Reset Controls (right edge, 48dp accessible touch targets)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(shape = CircleShape, color = ObsidianSurface.copy(alpha = 0.86f)) {
                IconButton(
                    onClick = {
                        zoom = UniverseMapMath.clampZoom(zoom * 1.25f)
                        panX = UniverseMapMath.clampPan(panX, canvasSize.width.toFloat(), zoom)
                        panY = UniverseMapMath.clampPan(panY, canvasSize.height.toFloat(), zoom)
                    },
                    modifier = Modifier.testTag("universe_zoom_in_button")
                ) {
                    Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = Color.White)
                }
            }
            Surface(shape = CircleShape, color = ObsidianSurface.copy(alpha = 0.86f)) {
                IconButton(
                    onClick = {
                        zoom = UniverseMapMath.clampZoom(zoom * 0.8f)
                        panX = UniverseMapMath.clampPan(panX, canvasSize.width.toFloat(), zoom)
                        panY = UniverseMapMath.clampPan(panY, canvasSize.height.toFloat(), zoom)
                    },
                    modifier = Modifier.testTag("universe_zoom_out_button")
                ) {
                    Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", tint = Color.White)
                }
            }
            Surface(shape = CircleShape, color = ObsidianSurface.copy(alpha = 0.86f)) {
                IconButton(
                    onClick = { focusOnZone(null) },
                    modifier = Modifier.testTag("universe_reset_camera_button")
                ) {
                    Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Reset overview", tint = CyanHighlight)
                }
            }
        }

        // Bottom Hint Bar when no zone is focused
        if (focusedZone == null) {
            VyoraGlassCard(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                borderColor = ElectricViolet.copy(alpha = 0.55f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Tap a planet or select a zone",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Text(
                            "Pinch to zoom • Drag to pan • Center orb opens Personal Home",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = { onOpenDiscovery(null) },
                        modifier = Modifier.testTag("universe_browse_all_button")
                    ) {
                        Text("Discover", color = CyanHighlight)
                    }
                }
            }
        }

        // Expandable Focused Zone Portal Drawer
        AnimatedVisibility(
            visible = focusedZone != null,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            focusedZone?.let { zone ->
                val zonePortals = remember(allPortals, zone) {
                    allPortals.filter { it.zone == zone }
                        .sortedWith(compareByDescending<UniversePortalItem> { it.featured }.thenByDescending { it.visitCount + it.favoriteCount })
                }
                Surface(
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = ObsidianSurface.copy(alpha = 0.96f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 370.dp)
                        .border(
                            1.dp,
                            zone.accentColor.copy(alpha = 0.55f),
                            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(zone.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                    VyoraBadge(label = "${zonePortals.size}", color = zone.accentColor)
                                }
                                Text(zone.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { onOpenDiscovery(zone) }) {
                                Text("See All", color = zone.accentColor)
                            }
                            IconButton(onClick = { focusOnZone(null) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close zone panel", tint = Color.White)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (zonePortals.isEmpty()) {
                            VyoraEmptyState(
                                title = "No Portals Open Yet",
                                subtitle = if (zone == UniverseZone.VIRTUAL_LIFE_CITY) {
                                    "Create your Personal World Portal from the Home orb above."
                                } else {
                                    "Publish a world or check back soon as new portals open here."
                                },
                                icon = Icons.Rounded.Public,
                                actionLabel = "Create World",
                                onAction = { showPersonalPortalDialog = true }
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(zonePortals, key = { it.id }) { portal ->
                                    PortalCompactRow(
                                        portal = portal,
                                        isFavorite = portal.sourceWorld?.id in favoriteIds,
                                        onClick = { onOpenPortalDetails(portal) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPersonalPortalDialog) {
        PersonalWorldPortalDialog(
            personalWorld = personalWorld,
            friends = acceptedFriends,
            currentUserName = currentUserName,
            onDismiss = { showPersonalPortalDialog = false },
            onOpenExisting = { world ->
                showPersonalPortalDialog = false
                onOpenPortalDetails(
                    UniversePortalItem(
                        id = "world_${world.id}",
                        title = world.title,
                        subtitle = world.theme.ifBlank { "Personal World" },
                        description = world.description,
                        zone = UniverseZone.fromId(world.category),
                        portalKind = "PERSONAL_HOME",
                        creatorId = world.ownerId,
                        creatorLabel = currentUserName,
                        visibility = world.visibility,
                        status = world.status,
                        rules = world.rules,
                        ageRating = world.ageRating,
                        featured = world.featured,
                        visitCount = world.visitCount,
                        favoriteCount = world.favoriteCount,
                        participantCount = world.participantCount,
                        sourceWorld = world
                    )
                )
            },
            onCreateWorld = { title, theme, category, desc, rules, visibility ->
                onCreatePersonalWorld(title, theme, category, desc, rules, visibility)
                showPersonalPortalDialog = false
            },
            onShare = { world ->
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Explore my VYORA world '${world.title}' (${world.visibility}).")
                }
                context.startActivity(Intent.createChooser(share, "Share Personal World"))
            },
            onInviteFriend = { friendUid, worldTitle ->
                onInviteFriend(friendUid, currentUserName, worldTitle)
            }
        )
    }
}

@Composable
private fun PortalCompactRow(
    portal: UniversePortalItem,
    isFavorite: Boolean,
    onClick: () -> Unit
) {
    VyoraGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        borderColor = portal.zone.accentColor.copy(alpha = 0.45f),
        onClick = onClick,
        contentPadding = PaddingValues(10.dp)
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
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        portal.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (portal.featured) VyoraBadge(label = "FEATURED", color = VipGold)
                    if (portal.visibility != "PUBLIC") {
                        Icon(Icons.Rounded.Lock, contentDescription = portal.visibility, tint = VipGold, modifier = Modifier.size(14.dp))
                    }
                    if (isFavorite) {
                        Icon(Icons.Rounded.Favorite, contentDescription = "Favorite", tint = Color(0xFFF472B6), modifier = Modifier.size(14.dp))
                    }
                }
                Text(
                    "${portal.creatorLabel} • ${portal.subtitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(portal.portalKind.replace('_', ' '), style = MaterialTheme.typography.labelSmall, color = portal.zone.accentColor)
                    if (portal.sourceWorld != null || portal.sourceEvent != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Rounded.Group, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(12.dp))
                            Text("${portal.participantCount} active", style = MaterialTheme.typography.labelSmall, color = EmeraldPulse)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalWorldPortalDialog(
    personalWorld: VirtualWorld?,
    friends: List<UserProfile>,
    currentUserName: String,
    onDismiss: () -> Unit,
    onOpenExisting: (VirtualWorld) -> Unit,
    onCreateWorld: (String, String, String, String, String, String) -> Unit,
    onShare: (VirtualWorld) -> Unit,
    onInviteFriend: (String, String) -> Unit
) {
    var creating by remember { mutableStateOf(personalWorld == null) }
    var title by remember { mutableStateOf("${currentUserName.ifBlank { "My" }} Sanctuary") }
    var theme by remember { mutableStateOf("Starlit Glass Villa") }
    var description by remember { mutableStateOf("Personal virtual home in the VYORA universe.") }
    var rules by remember { mutableStateOf("Be kind and respect everyone's creative space.") }
    var visibility by remember { mutableStateOf("FRIENDS_ONLY") }
    var selectedZone by remember { mutableStateOf(UniverseZone.VIRTUAL_LIFE_CITY) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text(if (creating) "Create Personal World" else "Personal World Portal") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!creating && personalWorld != null) {
                    Image(
                        painter = painterResource(id = drawableForZone(UniverseZone.fromId(personalWorld.category))),
                        contentDescription = personalWorld.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Text(personalWorld.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(personalWorld.description.ifBlank { "Your personal virtual home portal." }, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VyoraBadge(label = personalWorld.visibility, color = CyanHighlight)
                        VyoraBadge(label = "${personalWorld.visitCount} visits", color = EmeraldPulse)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onShare(personalWorld) }) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share")
                        }
                        TextButton(onClick = { creating = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New World")
                        }
                    }
                    if (friends.isNotEmpty()) {
                        Text("Invite Friends", style = MaterialTheme.typography.labelLarge, color = CyanHighlight)
                        friends.take(4).forEach { fr ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(fr.displayName.ifBlank { "@${fr.handle}" }, style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { onInviteFriend(fr.userId, personalWorld.title) }) {
                                    Text("Invite", color = VipGold)
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("World Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = theme, onValueChange = { theme = it }, label = { Text("Theme / Style") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rules, onValueChange = { rules = it }, label = { Text("World Rules") }, modifier = Modifier.fillMaxWidth())
                    Text("Access Permission", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("PUBLIC", "FRIENDS_ONLY", "PRIVATE").forEach { vis ->
                            FilterChip(selected = visibility == vis, onClick = { visibility = vis }, label = { Text(vis.replace('_', ' ')) })
                        }
                    }
                    Text("Universe Zone", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        UniverseZone.entries.forEach { z ->
                            FilterChip(selected = selectedZone == z, onClick = { selectedZone = z }, label = { Text(z.title) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!creating && personalWorld != null) {
                VyoraPrimaryButton(
                    text = "Open Portal",
                    onClick = { onOpenExisting(personalWorld) },
                    modifier = Modifier.width(150.dp)
                )
            } else {
                TextButton(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateWorld(title.trim(), theme.trim(), selectedZone.id, description.trim(), rules.trim(), visibility)
                        }
                    }
                ) { Text("Publish", color = CyanHighlight) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
