package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class MediaAsset(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val scope: String = "PUBLIC", // "PUBLIC", "PROFILE", "FEED", "CHAT"
    val mimeType: String = "image/jpeg",
    val dataBase64: String = "",
    val chunkCount: Long = 0L,
    val byteSize: Long = 0L,
    val durationMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MysteryProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val caseId: String = "",
    val discoveredClues: List<Long> = emptyList(),
    val selectedHypothesis: String = "",
    val attempts: Long = 0L,
    val status: String = "IN_PROGRESS", // "IN_PROGRESS", "SOLVED"
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MiniGameScore(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val worldId: String = "",
    val gameKey: String = "COSMIC_ORBS",
    val score: Long = 0L,
    val durationSeconds: Long = 25L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EventRsvp(
    @DocumentId val id: String = "",
    val eventId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val status: String = "GOING", // "GOING", "CHECKED_IN", "LEFT"
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EventRoomMessage(
    @DocumentId val id: String = "",
    val eventId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userDisplayName: String = "",
    val kind: String = "MARKETPLACE", // "MARKETPLACE", "MEMBERSHIP", "CREDITS"
    val itemId: String = "",
    val itemTitle: String = "",
    val itemCategory: String = "",
    val priceCredits: Long = 0L,
    val amountCents: Long = 0L,
    val currency: String = "USD",
    val status: String = "PENDING_VERIFICATION", // "PENDING_VERIFICATION", "FULFILLED", "REJECTED"
    val paymentRef: String = "",
    val fulfillmentNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorldPosition(
    @DocumentId val id: String = "",
    val worldId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val archetype: String = "",
    val x: Double = 0.5,
    val y: Double = 0.5,
    val accentHex: String = "#22D3EE",
    val emote: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OwnedItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemId: String = "",
    val title: String = "",
    val category: String = "Collectible",
    val priceCredits: Long = 0L,
    val equipped: Boolean = false,
    @ServerTimestamp val acquiredAt: Timestamp? = null
)

data class MembershipPlan(
    val tier: String,
    val title: String,
    val priceLabel: String,
    val amountCents: Long,
    val perks: List<String>
)

data class CreditPack(
    val id: String,
    val title: String,
    val credits: Long,
    val priceLabel: String,
    val amountCents: Long,
    val bonusLabel: String = ""
)

object VyoraCatalog {
    val membershipPlans = listOf(
        MembershipPlan(
            tier = "NOVA",
            title = "Nova Pass",
            priceLabel = "$4.99 / mo",
            amountCents = 499L,
            perks = listOf("Priority Portal Access", "Custom Nebula Profile Frame", "2x Creator Blueprint Slots")
        ),
        MembershipPlan(
            tier = "COSMIC",
            title = "Cosmic Elite",
            priceLabel = "$11.99 / mo",
            amountCents = 1199L,
            perks = listOf("All Nova perks", "Exclusive Cosmic Badges", "Featured Creator Submissions", "500 Monthly Bonus Credits")
        ),
        MembershipPlan(
            tier = "FOUNDER",
            title = "Founder Legend",
            priceLabel = "$24.99 / mo",
            amountCents = 2499L,
            perks = listOf("All Cosmic perks", "Gold Founder Emblem", "Early World Previews", "1,500 Monthly Bonus Credits")
        )
    )

    val creditPacks = listOf(
        CreditPack("pack_500", "500 Star Credits", 500L, "$2.99", 299L),
        CreditPack("pack_1200", "1,200 Star Credits", 1200L, "$5.99", 599L, "20% BONUS"),
        CreditPack("pack_3000", "3,000 Star Credits", 3000L, "$12.99", 1299L, "BEST VALUE")
    )
}

data class MysteryClue(
    val index: Long,
    val title: String,
    val detail: String
)

data class MysteryHypothesis(
    val id: String,
    val label: String,
    val isCorrect: Boolean
)

/** Deterministic clue/deduction builder so every Firestore MysteryCase is immediately playable */
object MysteryGameplayEngine {
    fun buildClues(case: MysteryCase): List<MysteryClue> {
        val count = case.clueCount.coerceIn(2L, 6L).toInt()
        val templates = listOf(
            "Signal Fragment" to "An encrypted beacon pulsed near the outer ring of '${case.title}' minutes before the incident.",
            "Witness Log" to "A station archive records an unregistered shuttle docking under a violet interference cloak.",
            "Broken Seal" to "The prism vault lock shows harmonic resonance matching an inside maintenance key.",
            "Star-Map Anomaly" to "Orbital coordinates were shifted by 4.2 degrees to conceal the final relay jump.",
            "Cipher Shard" to "Reassembled glyphs point directly to the rogue AI relay instead of an external raid.",
            "Final Echo" to "Timestamps prove the message was queued from inside the hub's own observatory core."
        )
        return (0 until count).map { idx ->
            val (t, d) = templates[idx % templates.size]
            MysteryClue(index = idx.toLong(), title = "Clue #${idx + 1}: $t", detail = d)
        }
    }

    fun buildHypotheses(case: MysteryCase): List<MysteryHypothesis> = listOf(
        MysteryHypothesis("ext_raid", "External pirate fleet raided the hub", false),
        MysteryHypothesis("inside_relay", "An inside relay spoofed the beacon to mask the vault breach", true),
        MysteryHypothesis("solar_storm", "A random solar storm erased all station telemetry", false)
    )

    fun calculateComboBonus(streak: Int): Long = when {
        streak >= 8 -> 4L
        streak >= 5 -> 3L
        streak >= 3 -> 2L
        else -> 1L
    }
}

/** Pure fulfillment resolution helpers for atomic Finance transactions & unit testing */
object OrderFulfillmentHelper {
    private val allowedTiers = setOf("FREE", "NOVA", "COSMIC", "FOUNDER")

    fun resolveMembershipTier(itemId: String): String {
        val raw = itemId.removePrefix("tier_").uppercase()
        return if (raw in allowedTiers) raw else "NOVA"
    }

    fun resolveCreditsToGrant(order: OrderRequest): Long {
        if (order.priceCredits > 0L) return order.priceCredits
        return VyoraCatalog.creditPacks.firstOrNull { it.id == order.itemId }?.credits ?: 0L
    }

    fun computeNewCreditsAfterPurchase(currentBalance: Long, cost: Long): Long? {
        if (cost <= 0L) return currentBalance
        return if (currentBalance >= cost) currentBalance - cost else null
    }
}
