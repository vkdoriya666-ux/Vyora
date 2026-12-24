package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AdminRole(val label: String) {
    SUPER_ADMIN("Super Admin"),
    MODERATOR("Moderator"),
    SUPPORT_ADMIN("Support Admin"),
    FINANCE_ADMIN("Finance Admin");

    companion object {
        fun fromRaw(raw: String?): AdminRole? =
            entries.firstOrNull { it.name == raw }
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val profileCompleted: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val ageVerified: Boolean = false,
    val ageGroup: String = "18_PLUS",
    val emailVerified: Boolean = false,
    val phoneVerified: Boolean = false,
    val termsAccepted: Boolean = false,
    val membershipTier: String = "FREE",
    val creditsBalance: Long = 0L,
    val status: String = "ACTIVE",
    @ServerTimestamp val lastLoginAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val handle: String = "",
    val displayName: String = "",
    val bio: String = "",
    val archetype: String = "Explorer",
    val photoUrl: String = "",
    val avatarId: String = "celestial_01",
    val profileTheme: String = "MIDNIGHT_VIOLET",
    val interests: List<String> = emptyList(),
    val profileVisibility: String = "PUBLIC",
    val friendRequestPreference: String = "EVERYONE",
    val discoveryEnabled: Boolean = true,
    val xp: Long = 0L,
    val level: Long = 1L,
    val usernameChangedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UsernameReservation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VirtualWorld(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val theme: String = "",
    val category: String = "SOCIAL_GALAXY",
    val description: String = "",
    val atmosphere: String = "",
    val rules: String = "",
    val visibility: String = "PUBLIC",
    val status: String = "ACTIVE",
    val approvalStatus: String = "APPROVED",
    val featured: Boolean = false,
    val portalVisible: Boolean = true,
    val ageRating: String = "ALL",
    val visitCount: Long = 0L,
    val favoriteCount: Long = 0L,
    val participantCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AvatarConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val style: String = "Celestial",
    val accentHex: String = "#8B5CF6",
    val selected: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Mission(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Explorer",
    val difficulty: String = "INITIATE",
    val rewardXp: Long = 100L,
    val rewardCredits: Long = 50L,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MysteryCase(
    @DocumentId val id: String = "",
    val title: String = "",
    val synopsis: String = "",
    val difficulty: String = "VANGUARD",
    val rewardXp: Long = 250L,
    val clueCount: Long = 3L,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiCreation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creationType: String = "WORLD",
    val prompt: String = "",
    val title: String = "",
    val summary: String = "",
    val details: String = "",
    val modelName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiCharacter(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val archetype: String = "",
    val personality: String = "",
    val greeting: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorItem(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val category: String = "Wearable",
    val description: String = "",
    val priceCredits: Long = 0L,
    val status: String = "DRAFT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketplaceListing(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val title: String = "",
    val category: String = "World Pack",
    val description: String = "",
    val priceCredits: Long = 0L,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Membership(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tier: String = "FREE",
    val status: String = "ACTIVE",
    val provider: String = "GOOGLE_PLAY",
    val productId: String = "",
    val verified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TransactionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val kind: String = "MEMBERSHIP",
    val amountCents: Long = 0L,
    val currency: String = "USD",
    val provider: String = "GOOGLE_PLAY",
    val status: String = "PENDING",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "SYSTEM",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "world",
    val targetId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Summit",
    val portalZone: String = "LIVE_EVENT_GALAXY",
    val worldId: String = "",
    val visibility: String = "PUBLIC",
    val featured: Boolean = false,
    val participantCount: Long = 0L,
    val status: String = "SCHEDULED",
    val hostId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "SUPPORT_ADMIN",
    val status: String = "ACTIVE",
    val grantedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSetting(
    @DocumentId val id: String = "",
    val label: String = "",
    val value: String = "",
    val category: String = "General",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeatureFlag(
    @DocumentId val id: String = "",
    val label: String = "",
    val description: String = "",
    val enabled: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Friendship(
    @DocumentId val id: String = "",
    val requesterId: String = "",
    val recipientId: String = "",
    val memberUids: List<String> = emptyList(),
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val title: String = "",
    val type: String = "DIRECT",
    val groupDescription: String = "",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val typingUids: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val lastReadBy: Map<String, Long> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val memberUids: List<String> = emptyList(),
    val body: String = "",
    val messageType: String = "TEXT",
    val mediaAssetId: String = "",
    val mediaDurationMs: Long = 0L,
    val replyToMessageId: String = "",
    val replyPreview: String = "",
    val reactions: Map<String, List<String>> = emptyMap(),
    val readByUids: List<String> = emptyList(),
    val deletedForUids: List<String> = emptyList(),
    val deletedForAll: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AiBlueprintResult(
    val title: String,
    val theme: String,
    val summary: String,
    val details: String,
    val modelName: String
)
