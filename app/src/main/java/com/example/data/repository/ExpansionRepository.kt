package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.core.MediaHelper
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.EventRoomMessage
import com.example.data.model.EventRsvp
import com.example.data.model.MarketplaceListing
import com.example.data.model.MediaAsset
import com.example.data.model.MiniGameScore
import com.example.data.model.MysteryProgress
import com.example.data.model.OrderRequest
import com.example.data.model.OwnedItem
import com.example.data.model.WorldPosition
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

class ExpansionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val mediaCache = ConcurrentHashMap<String, MediaAsset>()

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Authentication required.")

    private fun <T> Flow<List<T>>.guard(path: String): Flow<List<T>> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            handleFirestoreError(fsError ?: error, OperationType.LIST, path)
            throw error
        }

    // --- MEDIA ASSETS (single-doc + chunked large media) ---
    suspend fun uploadImageAsset(context: Context, uri: Uri, scope: String, maxDim: Int = 1080): Result<String> {
        return try {
            val uid = requireUid()
            val encoded = MediaHelper.compressImageUri(context, uri, maxDim).getOrThrow()
            val ref = db.collection("media_assets").document()
            val fullBase64 = if (encoded.chunks.isEmpty()) encoded.base64 else encoded.chunks.joinToString("")
            val batch = db.batch()
            batch.set(
                ref,
                mapOf(
                    "ownerId" to uid,
                    "scope" to scope,
                    "mimeType" to encoded.mimeType,
                    "dataBase64" to encoded.base64,
                    "chunkCount" to encoded.chunks.size.toLong(),
                    "byteSize" to encoded.byteSize,
                    "durationMs" to 0L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            encoded.chunks.forEachIndexed { idx, chunk ->
                val chunkRef = db.collection("media_chunks").document("${ref.id}_$idx")
                batch.set(
                    chunkRef,
                    mapOf(
                        "assetId" to ref.id,
                        "index" to idx.toLong(),
                        "ownerId" to uid,
                        "dataBase64" to chunk,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            mediaCache[ref.id] = MediaAsset(
                id = ref.id,
                ownerId = uid,
                scope = scope,
                mimeType = encoded.mimeType,
                dataBase64 = fullBase64,
                chunkCount = encoded.chunks.size.toLong(),
                byteSize = encoded.byteSize
            )
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "media_assets")
            Result.failure(e)
        }
    }

    suspend fun uploadVoiceAsset(filePath: String, durationMs: Long): Result<String> {
        return try {
            val uid = requireUid()
            val encoded = MediaHelper.encodeVoiceFile(filePath).getOrThrow()
            val ref = db.collection("media_assets").document()
            val safeDur = durationMs.coerceIn(0L, 120_000L)
            val fullBase64 = if (encoded.chunks.isEmpty()) encoded.base64 else encoded.chunks.joinToString("")
            val batch = db.batch()
            batch.set(
                ref,
                mapOf(
                    "ownerId" to uid,
                    "scope" to "CHAT",
                    "mimeType" to encoded.mimeType,
                    "dataBase64" to encoded.base64,
                    "chunkCount" to encoded.chunks.size.toLong(),
                    "byteSize" to encoded.byteSize,
                    "durationMs" to safeDur,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            encoded.chunks.forEachIndexed { idx, chunk ->
                val chunkRef = db.collection("media_chunks").document("${ref.id}_$idx")
                batch.set(
                    chunkRef,
                    mapOf(
                        "assetId" to ref.id,
                        "index" to idx.toLong(),
                        "ownerId" to uid,
                        "dataBase64" to chunk,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            mediaCache[ref.id] = MediaAsset(
                id = ref.id,
                ownerId = uid,
                scope = "CHAT",
                mimeType = encoded.mimeType,
                dataBase64 = fullBase64,
                chunkCount = encoded.chunks.size.toLong(),
                byteSize = encoded.byteSize,
                durationMs = safeDur
            )
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "media_assets")
            Result.failure(e)
        }
    }

    suspend fun fetchMediaAsset(assetId: String): MediaAsset? {
        if (assetId.isBlank()) return null
        mediaCache[assetId]?.let { return it }
        return try {
            val doc = db.collection("media_assets").document(assetId).get().await()
            val rawAsset = doc.toObject(MediaAsset::class.java) ?: return null
            val resolved = if (rawAsset.chunkCount > 0L && rawAsset.dataBase64.isEmpty()) {
                val chunkSnap = db.collection("media_chunks")
                    .whereEqualTo("assetId", assetId)
                    .get()
                    .await()
                val ordered = chunkSnap.documents.mapNotNull { c ->
                    val idx = c.getLong("index")?.toInt() ?: return@mapNotNull null
                    val data = c.getString("dataBase64") ?: return@mapNotNull null
                    idx to data
                }
                if (ordered.size < rawAsset.chunkCount.toInt()) return null
                rawAsset.copy(dataBase64 = MediaHelper.reassembleBase64Chunks(ordered))
            } else {
                rawAsset
            }
            mediaCache[assetId] = resolved
            resolved
        } catch (_: Exception) {
            null
        }
    }

    // --- MYSTERY GAMEPLAY ---
    fun observeMyMysteryProgress(uid: String): Flow<List<MysteryProgress>> =
        db.collection("mystery_progress").whereEqualTo("userId", uid).snapshots()
            .map { it.toObjects(MysteryProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("mystery_progress")

    suspend fun saveMysteryProgress(
        caseId: String,
        discoveredClues: List<Long>,
        selectedHypothesis: String,
        attempts: Long,
        status: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val docId = "${uid}_$caseId"
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "caseId" to caseId,
                "discoveredClues" to discoveredClues.distinct().sorted(),
                "selectedHypothesis" to selectedHypothesis,
                "attempts" to attempts.coerceIn(0L, 500L),
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("mystery_progress").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "mystery_progress")
            Result.failure(e)
        }
    }

    // --- MINI-GAME SCORES ---
    fun observeLeaderboard(worldId: String?): Flow<List<MiniGameScore>> {
        val base = db.collection("mini_game_scores")
        val query = if (!worldId.isNullOrBlank()) base.whereEqualTo("worldId", worldId) else base
        return query.snapshots()
            .map { snap ->
                snap.toObjects(MiniGameScore::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.score }
            }
            .guard("mini_game_scores")
    }

    suspend fun submitMiniGameScore(
        displayName: String,
        worldId: String,
        gameKey: String,
        score: Long,
        durationSeconds: Long
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            db.collection("mini_game_scores").document().set(
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName.ifBlank { "Explorer" }.take(60),
                    "worldId" to worldId,
                    "gameKey" to gameKey.take(40),
                    "score" to score.coerceIn(0L, 100_000L),
                    "durationSeconds" to durationSeconds.coerceIn(1L, 600L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "mini_game_scores")
            Result.failure(e)
        }
    }

    // --- LIVE EVENT ROOMS ---
    fun observeEventRsvps(eventId: String): Flow<List<EventRsvp>> =
        db.collection("event_rsvps").whereEqualTo("eventId", eventId).snapshots()
            .map { it.toObjects(EventRsvp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("event_rsvps")

    fun observeEventMessages(eventId: String): Flow<List<EventRoomMessage>> =
        db.collection("event_room_messages").whereEqualTo("eventId", eventId).snapshots()
            .map { snap ->
                snap.toObjects(EventRoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
            .guard("event_room_messages")

    suspend fun setEventRsvp(eventId: String, displayName: String, status: String): Result<Unit> {
        return try {
            val uid = requireUid()
            val id = "${eventId}_$uid"
            db.collection("event_rsvps").document(id).set(
                mapOf(
                    "eventId" to eventId,
                    "userId" to uid,
                    "displayName" to displayName.ifBlank { "Explorer" }.take(60),
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "event_rsvps")
            Result.failure(e)
        }
    }

    suspend fun sendEventMessage(eventId: String, senderName: String, body: String): Result<Unit> {
        val clean = body.trim().take(600)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
        return try {
            val uid = requireUid()
            db.collection("event_room_messages").document().set(
                mapOf(
                    "eventId" to eventId,
                    "senderId" to uid,
                    "senderName" to senderName.ifBlank { "Explorer" }.take(60),
                    "body" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "event_room_messages")
            Result.failure(e)
        }
    }

    // --- MARKETPLACE, INVENTORY & BILLING INTENTS ---
    fun observeMyOrders(uid: String): Flow<List<OrderRequest>> =
        db.collection("order_requests").whereEqualTo("userId", uid).snapshots()
            .map { snap ->
                snap.toObjects(OrderRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guard("order_requests")

    fun observeMyOwnedItems(uid: String): Flow<List<OwnedItem>> =
        db.collection("owned_items").whereEqualTo("userId", uid).snapshots()
            .map { snap ->
                snap.toObjects(OwnedItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.acquiredAt?.seconds ?: 0L }
            }
            .guard("owned_items")

    suspend fun claimFreeMarketplaceItem(item: MarketplaceListing): Result<Unit> {
        if (item.priceCredits != 0L) {
            return Result.failure(IllegalArgumentException("Paid items require checkout verification."))
        }
        return try {
            val uid = requireUid()
            val ownedId = "${uid}_${item.id}"
            db.collection("owned_items").document(ownedId).set(
                mapOf(
                    "userId" to uid,
                    "itemId" to item.id,
                    "title" to item.title.take(100),
                    "category" to item.category.take(40),
                    "priceCredits" to 0L,
                    "equipped" to false,
                    "acquiredAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "owned_items")
            Result.failure(e)
        }
    }

    suspend fun createOrderRequest(
        userDisplayName: String,
        kind: String,
        itemId: String,
        itemTitle: String,
        itemCategory: String,
        priceCredits: Long,
        amountCents: Long,
        currency: String = "USD",
        paymentRef: String = ""
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "userDisplayName" to userDisplayName.ifBlank { "Explorer" }.take(60),
                "kind" to kind,
                "itemId" to itemId.take(128),
                "itemTitle" to itemTitle.take(100),
                "itemCategory" to itemCategory.take(40),
                "priceCredits" to priceCredits.coerceAtLeast(0L),
                "amountCents" to amountCents.coerceAtLeast(0L),
                "currency" to currency.uppercase().take(3),
                "status" to "PENDING_VERIFICATION",
                "fulfillmentNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (paymentRef.isNotBlank()) {
                payload["paymentRef"] = paymentRef.trim().take(120)
            }
            db.collection("order_requests").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "order_requests")
            Result.failure(e)
        }
    }

    suspend fun toggleOwnedItemEquipped(owned: OwnedItem): Result<Unit> {
        return try {
            requireUid()
            db.collection("owned_items").document(owned.id).update(
                mapOf("equipped" to !owned.equipped)
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "owned_items/${owned.id}")
            Result.failure(e)
        }
    }

    // --- LIVE 2.5D MULTIPLAYER WORLD POSITIONS ---
    fun observeWorldPositions(worldId: String): Flow<List<WorldPosition>> =
        db.collection("world_positions").whereEqualTo("worldId", worldId).snapshots()
            .map { it.toObjects(WorldPosition::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("world_positions")

    suspend fun upsertWorldPosition(
        worldId: String,
        displayName: String,
        archetype: String,
        x: Float,
        y: Float,
        accentHex: String,
        emote: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val posId = "${worldId}_$uid"
            db.collection("world_positions").document(posId).set(
                mapOf(
                    "worldId" to worldId,
                    "userId" to uid,
                    "displayName" to displayName.ifBlank { "Explorer" }.take(60),
                    "archetype" to archetype.take(40),
                    "x" to x.toDouble().coerceIn(0.05, 0.95),
                    "y" to y.toDouble().coerceIn(0.08, 0.92),
                    "accentHex" to accentHex.take(16),
                    "emote" to emote.take(16),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "world_positions")
            Result.failure(e)
        }
    }

    suspend fun clearWorldPosition(worldId: String): Result<Unit> {
        return try {
            val uid = requireUid()
            db.collection("world_positions").document("${worldId}_$uid").delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }
}
