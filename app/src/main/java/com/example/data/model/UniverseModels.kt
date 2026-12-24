package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UniverseZone(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    /** Normalized map coordinate in [-1f, 1f] space around universe center */
    val mapX: Float,
    val mapY: Float,
    val planetRadius: Float
) {
    SOCIAL_GALAXY(
        id = "SOCIAL_GALAXY",
        title = "Social Galaxy",
        subtitle = "Public hangouts, friends' spaces & community worlds",
        accentColor = Color(0xFF22D3EE),
        mapX = -0.58f,
        mapY = -0.44f,
        planetRadius = 56f
    ),
    MYSTERY_DIMENSION(
        id = "MYSTERY_DIMENSION",
        title = "Mystery Dimension",
        subtitle = "Detective worlds, hidden clues & story cases",
        accentColor = Color(0xFF8B5CF6),
        mapX = 0.56f,
        mapY = -0.42f,
        planetRadius = 58f
    ),
    MULTIPLAYER_ARENA(
        id = "MULTIPLAYER_ARENA",
        title = "Multiplayer Arena",
        subtitle = "Squad missions, challenges & team adventures",
        accentColor = Color(0xFF4F7DFF),
        mapX = -0.70f,
        mapY = 0.14f,
        planetRadius = 54f
    ),
    AI_CREATION_GALAXY(
        id = "AI_CREATION_GALAXY",
        title = "AI Creation Galaxy",
        subtitle = "AI worlds, companions & story portals",
        accentColor = Color(0xFFC084FC),
        mapX = 0.68f,
        mapY = 0.12f,
        planetRadius = 55f
    ),
    VIRTUAL_LIFE_CITY(
        id = "VIRTUAL_LIFE_CITY",
        title = "Virtual Life City",
        subtitle = "Personal homes, avatar spaces & fashion",
        accentColor = Color(0xFF34D399),
        mapX = -0.44f,
        mapY = 0.56f,
        planetRadius = 52f
    ),
    CREATOR_GALAXY(
        id = "CREATOR_GALAXY",
        title = "Creator Galaxy",
        subtitle = "Creator worlds, mini-games & marketplace realms",
        accentColor = Color(0xFFF5C451),
        mapX = 0.44f,
        mapY = 0.56f,
        planetRadius = 54f
    ),
    LIVE_EVENT_GALAXY(
        id = "LIVE_EVENT_GALAXY",
        title = "Live Event Galaxy",
        subtitle = "Scheduled summits, creator & limited-time events",
        accentColor = Color(0xFFF59E0B),
        mapX = 0.0f,
        mapY = -0.66f,
        planetRadius = 50f
    );

    companion object {
        fun fromId(raw: String?): UniverseZone =
            entries.firstOrNull { it.id == raw } ?: SOCIAL_GALAXY
    }
}

/** Unified lightweight portal representation for the map & discovery sheets */
data class UniversePortalItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val zone: UniverseZone,
    val portalKind: String, // "WORLD", "CREATOR_WORLD", "MYSTERY", "MISSION", "EVENT", "AI_COMPANION", "PERSONAL_HOME"
    val creatorId: String = "",
    val creatorLabel: String = "VYORA",
    val visibility: String = "PUBLIC",
    val status: String = "ACTIVE",
    val rules: String = "",
    val ageRating: String = "ALL",
    val featured: Boolean = false,
    val visitCount: Long = 0L,
    val favoriteCount: Long = 0L,
    val participantCount: Long = 0L,
    val sourceWorld: VirtualWorld? = null,
    val sourceCreatorWorld: CreatorWorld? = null,
    val sourceMystery: MysteryCase? = null,
    val sourceMission: Mission? = null,
    val sourceEvent: LiveEvent? = null,
    val sourceCharacter: AiCharacter? = null
)

@Keep
@IgnoreExtraProperties
data class WorldCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val zoneKey: String = "SOCIAL_GALAXY",
    val description: String = "",
    val accentHex: String = "#22D3EE",
    val enabled: Boolean = true,
    val sortOrder: Long = 0L,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorldVisit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val worldId: String = "",
    val worldTitle: String = "",
    val category: String = "SOCIAL_GALAXY",
    val durationSeconds: Long = 0L,
    @ServerTimestamp val enteredAt: Timestamp? = null,
    @ServerTimestamp val exitedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorldFavorite(
    @DocumentId val id: String = "",
    val userId: String = "",
    val worldId: String = "",
    val worldTitle: String = "",
    val category: String = "SOCIAL_GALAXY",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorldAccessRequest(
    @DocumentId val id: String = "",
    val worldId: String = "",
    val worldTitle: String = "",
    val worldOwnerId: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val message: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorldParticipant(
    @DocumentId val id: String = "",
    val worldId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val active: Boolean = true,
    @ServerTimestamp val enteredAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorWorld(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val category: String = "CREATOR_GALAXY",
    val description: String = "",
    val rules: String = "",
    val priceCredits: Long = 0L,
    val visibility: String = "PUBLIC",
    val status: String = "SUBMITTED",
    val featured: Boolean = false,
    val visitCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/** Simple pure math helpers for map camera & hit-testing (unit-testable) */
object UniverseMapMath {
    const val MIN_ZOOM = 0.65f
    const val MAX_ZOOM = 2.4f

    fun clampZoom(zoom: Float): Float = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)

    fun clampPan(offset: Float, canvasSize: Float, zoom: Float): Float {
        val limit = (canvasSize * 0.55f * zoom).coerceAtLeast(180f)
        return offset.coerceIn(-limit, limit)
    }

    fun hitTestZone(
        tapX: Float,
        tapY: Float,
        centerX: Float,
        centerY: Float,
        radiusScale: Float,
        panX: Float,
        panY: Float,
        zoom: Float
    ): UniverseZone? {
        val worldX = (tapX - centerX - panX) / zoom
        val worldY = (tapY - centerY - panY) / zoom
        return UniverseZone.entries.firstOrNull { zone ->
            val zx = zone.mapX * radiusScale
            val zy = zone.mapY * radiusScale
            val dx = worldX - zx
            val dy = worldY - zy
            val hitRadius = zone.planetRadius * 1.25f
            (dx * dx + dy * dy) <= (hitRadius * hitRadius)
        }
    }
}
