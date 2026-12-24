package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.CreatorWorld
import com.example.data.model.VirtualWorld
import com.example.data.model.WorldAccessRequest
import com.example.data.model.WorldCategory
import com.example.data.model.WorldFavorite
import com.example.data.model.WorldParticipant
import com.example.data.model.WorldVisit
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

class UniverseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Sign in required.")

    private fun <T> Flow<List<T>>.guardStream(uid: String, path: String): Flow<List<T>> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(fsError ?: error, OperationType.LIST, path)
            }
            throw error
        }

    fun observeWorldCategories(uid: String): Flow<List<WorldCategory>> =
        db.collection("world_categories")
            .snapshots()
            .map { snap ->
                snap.toObjects(WorldCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .guardStream(uid, "world_categories")

    fun observePublicCreatorWorlds(uid: String): Flow<List<CreatorWorld>> =
        db.collection("creator_worlds")
            .whereEqualTo("status", "APPROVED")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(CreatorWorld::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.visitCount }
            }
            .guardStream(uid, "creator_worlds")

    fun observeMyCreatorWorlds(uid: String): Flow<List<CreatorWorld>> =
        db.collection("creator_worlds")
            .whereEqualTo("ownerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(CreatorWorld::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .guardStream(uid, "creator_worlds")

    fun observeMyVisits(uid: String): Flow<List<WorldVisit>> =
        db.collection("world_visits")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(WorldVisit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.enteredAt?.seconds ?: Long.MAX_VALUE }
            }
            .guardStream(uid, "world_visits")

    fun observeMyFavorites(uid: String): Flow<List<WorldFavorite>> =
        db.collection("world_favorites")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { it.toObjects(WorldFavorite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardStream(uid, "world_favorites")

    fun observeMyAccessRequests(uid: String): Flow<List<WorldAccessRequest>> =
        db.collection("world_access_requests")
            .whereEqualTo("requesterId", uid)
            .snapshots()
            .map { it.toObjects(WorldAccessRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardStream(uid, "world_access_requests")

    fun observeIncomingAccessRequests(uid: String): Flow<List<WorldAccessRequest>> =
        db.collection("world_access_requests")
            .whereEqualTo("worldOwnerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(WorldAccessRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .guardStream(uid, "world_access_requests")

    fun observeActiveParticipants(uid: String, worldId: String): Flow<List<WorldParticipant>> =
        db.collection("world_participants")
            .whereEqualTo("worldId", worldId)
            .whereEqualTo("active", true)
            .snapshots()
            .map { it.toObjects(WorldParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardStream(uid, "world_participants")

    /** Creates or updates a user's personal world or published realm */
    suspend fun createUniverseWorld(
        title: String,
        theme: String,
        category: String,
        description: String,
        atmosphere: String,
        rules: String,
        visibility: String,
        ageRating: String = "ALL"
    ): Result<String> {
        val uid = requireUid()
        val safeVis = if (visibility in listOf("PUBLIC", "FRIENDS_ONLY", "PRIVATE")) visibility else "PUBLIC"
        val safeAge = if (ageRating in listOf("ALL", "13_PLUS", "18_PLUS")) ageRating else "ALL"
        val docRef = db.collection("virtual_worlds").document()
        return try {
            docRef.set(
                mapOf(
                    "ownerId" to uid,
                    "title" to title.trim().take(80),
                    "theme" to theme.trim().take(40).ifEmpty { "Celestial" },
                    "category" to category.trim().take(40).ifEmpty { "SOCIAL_GALAXY" },
                    "description" to description.trim().take(600),
                    "atmosphere" to atmosphere.trim().take(120),
                    "rules" to rules.trim().take(600),
                    "visibility" to safeVis,
                    "status" to "ACTIVE",
                    "approvalStatus" to "APPROVED",
                    "featured" to false,
                    "portalVisible" to true,
                    "ageRating" to safeAge,
                    "visitCount" to 0L,
                    "favoriteCount" to 0L,
                    "participantCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateWorldSettings(
        worldId: String,
        title: String,
        description: String,
        rules: String,
        visibility: String,
        category: String
    ): Result<Unit> = try {
        requireUid()
        val safeVis = if (visibility in listOf("PUBLIC", "FRIENDS_ONLY", "PRIVATE")) visibility else "PUBLIC"
        db.collection("virtual_worlds").document(worldId).update(
            mapOf(
                "title" to title.trim().take(80),
                "description" to description.trim().take(600),
                "rules" to rules.trim().take(600),
                "visibility" to safeVis,
                "category" to category.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "virtual_worlds/$worldId")
        Result.failure(e)
    }

    suspend fun toggleFavoriteWorld(
        worldId: String,
        worldTitle: String,
        category: String,
        isVirtualWorldDoc: Boolean
    ): Result<Boolean> {
        val uid = requireUid()
        val favId = "${uid}_${worldId}"
        val favRef = db.collection("world_favorites").document(favId)
        val worldRef = db.collection("virtual_worlds").document(worldId)
        return try {
            val nowFav = db.runTransaction { tx ->
                val favSnap = tx.get(favRef)
                val worldSnap = if (isVirtualWorldDoc) tx.get(worldRef) else null
                if (favSnap.exists()) {
                    tx.delete(favRef)
                    if (worldSnap != null && worldSnap.exists()) {
                        val curr = worldSnap.getLong("favoriteCount") ?: 0L
                        tx.update(
                            worldRef,
                            mapOf(
                                "favoriteCount" to (curr - 1L).coerceAtLeast(0L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    false
                } else {
                    tx.set(
                        favRef,
                        mapOf(
                            "userId" to uid,
                            "worldId" to worldId,
                            "worldTitle" to worldTitle.take(120),
                            "category" to category.take(40),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (worldSnap != null && worldSnap.exists()) {
                        val curr = worldSnap.getLong("favoriteCount") ?: 0L
                        tx.update(
                            worldRef,
                            mapOf(
                                "favoriteCount" to curr + 1L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    true
                }
            }.await()
            Result.success(nowFav)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "world_favorites/$favId")
            Result.failure(e)
        }
    }

    /** Enters a world: creates real visit history, updates active participant presence, increments visitCount safely */
    suspend fun enterWorld(
        worldId: String,
        worldTitle: String,
        category: String,
        displayName: String,
        isVirtualWorldDoc: Boolean
    ): Result<String> {
        val uid = requireUid()
        val visitRef = db.collection("world_visits").document()
        val partRef = db.collection("world_participants").document("${worldId}_${uid}")
        val worldRef = db.collection("virtual_worlds").document(worldId)
        return try {
            val batch = db.batch()
            batch.set(
                visitRef,
                mapOf(
                    "userId" to uid,
                    "worldId" to worldId,
                    "worldTitle" to worldTitle.take(120),
                    "category" to category.take(40),
                    "durationSeconds" to 0L,
                    "enteredAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                partRef,
                mapOf(
                    "worldId" to worldId,
                    "userId" to uid,
                    "displayName" to displayName.trim().take(80).ifEmpty { "Explorer" },
                    "active" to true,
                    "enteredAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            if (isVirtualWorldDoc) {
                try {
                    db.runTransaction { tx ->
                        val snap = tx.get(worldRef)
                        if (snap.exists()) {
                            val visits = snap.getLong("visitCount") ?: 0L
                            tx.update(worldRef, mapOf("visitCount" to visits + 1L, "updatedAt" to FieldValue.serverTimestamp()))
                        }
                    }.await()
                } catch (_: Exception) {
                    // Counter update failure should not block entering the world
                }
            }
            Result.success(visitRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, visitRef.path)
            Result.failure(e)
        }
    }

    /** Exits a world: updates visit duration & clears active participant flag */
    suspend fun exitWorld(
        worldId: String,
        visitId: String?,
        durationSeconds: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val batch = db.batch()
            if (!visitId.isNullOrBlank()) {
                batch.update(
                    db.collection("world_visits").document(visitId),
                    mapOf(
                        "durationSeconds" to durationSeconds.coerceIn(0L, 86_400L),
                        "exitedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                db.collection("world_participants").document("${worldId}_${uid}"),
                mapOf(
                    "active" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    /** Requests entry into a PRIVATE or FRIENDS_ONLY world */
    suspend fun requestWorldAccess(
        world: VirtualWorld,
        requesterName: String,
        message: String
    ): Result<Unit> {
        val uid = requireUid()
        if (world.ownerId == uid) return Result.success(Unit)
        val reqId = "${world.id}_${uid}"
        val ref = db.collection("world_access_requests").document(reqId)
        return try {
            ref.set(
                mapOf(
                    "worldId" to world.id,
                    "worldTitle" to world.title.take(120),
                    "worldOwnerId" to world.ownerId,
                    "requesterId" to uid,
                    "requesterName" to requesterName.trim().take(80).ifEmpty { "Explorer" },
                    "message" to message.trim().take(300),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // Send scoped notification to world owner
            try {
                db.collection("notifications").document().set(
                    mapOf(
                        "userId" to world.ownerId,
                        "title" to "World Access Request",
                        "body" to "$requesterName requested entry to ${world.title}.",
                        "category" to "SOCIAL",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun respondAccessRequest(requestId: String, status: String): Result<Unit> = try {
        requireUid()
        val safe = if (status in listOf("APPROVED", "REJECTED")) status else "REJECTED"
        db.collection("world_access_requests").document(requestId).update(
            mapOf("status" to safe, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "world_access_requests/$requestId")
        Result.failure(e)
    }

    suspend fun submitCreatorWorld(
        title: String,
        category: String,
        description: String,
        rules: String,
        priceCredits: Long,
        visibility: String = "PUBLIC"
    ): Result<String> {
        val uid = requireUid()
        val safeVis = if (visibility in listOf("PUBLIC", "FRIENDS_ONLY", "PRIVATE")) visibility else "PUBLIC"
        val ref = db.collection("creator_worlds").document()
        return try {
            ref.set(
                mapOf(
                    "ownerId" to uid,
                    "title" to title.trim().take(80),
                    "category" to category.trim().take(40).ifEmpty { "CREATOR_GALAXY" },
                    "description" to description.trim().take(600),
                    "rules" to rules.trim().take(600),
                    "priceCredits" to priceCredits.coerceIn(0L, 1_000_000L),
                    "visibility" to safeVis,
                    "status" to "SUBMITTED",
                    "featured" to false,
                    "visitCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun sendWorldInviteNotification(recipientUid: String, senderName: String, worldTitle: String): Result<Unit> = try {
        requireUid()
        db.collection("notifications").document().set(
            mapOf(
                "userId" to recipientUid,
                "title" to "Universe Invite",
                "body" to "$senderName invited you to visit $worldTitle.",
                "category" to "EVENT",
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
