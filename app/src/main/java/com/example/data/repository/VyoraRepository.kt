package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.AuthValidation
import com.example.core.OperationType
import com.example.core.PendingSignupMetadata
import com.example.core.handleFirestoreError
import com.example.data.model.AiCharacter
import com.example.data.model.AiCreation
import com.example.data.model.AvatarConfig
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.CreatorItem
import com.example.data.model.Friendship
import com.example.data.model.LiveEvent
import com.example.data.model.MarketplaceListing
import com.example.data.model.Mission
import com.example.data.model.ModerationReport
import com.example.data.model.MysteryCase
import com.example.data.model.NotificationItem
import com.example.data.model.UserAccount
import com.example.data.model.UserProfile
import com.example.data.model.VirtualWorld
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

class VyoraRepository(
    val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing VYORA.")

    private fun <T> Flow<List<T>>.logFirestoreErrors(uid: String, path: String): Flow<List<T>> =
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

    // --- ACCOUNT & PROFILE ---
    fun observeUserAccount(uid: String): Flow<UserAccount?> =
        db.collection("users").document(uid).snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsError ?: error, OperationType.GET, "users/$uid")
                }
                throw error
            }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("user_profiles").document(uid).snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsError ?: error, OperationType.GET, "user_profiles/$uid")
                }
                throw error
            }

    suspend fun ensureUserAccountInitialized(
        uid: String,
        email: String?,
        displayName: String?,
        photoUrl: String?,
        signupMeta: PendingSignupMetadata? = null
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user mismatch." }
            val currentUser = auth.currentUser
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = signupMeta?.fullName?.trim()?.take(60)?.takeUnless { it.isEmpty() }
                    ?: displayName?.trim()?.take(60).takeUnless { it.isNullOrEmpty() }
                    ?: "Explorer"
                val payload = mapOf(
                    "userId" to uid,
                    "email" to (email ?: currentUser?.email)?.take(254),
                    "phoneNumber" to (signupMeta?.phoneE164?.takeIf { it.isNotBlank() } ?: currentUser?.phoneNumber)?.take(24),
                    "displayName" to safeName,
                    "photoUrl" to photoUrl?.take(500),
                    "profileCompleted" to false,
                    "onboardingCompleted" to false,
                    "ageVerified" to (signupMeta?.ageVerified ?: false),
                    "ageGroup" to (signupMeta?.ageGroup ?: "18_PLUS"),
                    "emailVerified" to (currentUser?.isEmailVerified == true),
                    "phoneVerified" to (!currentUser?.phoneNumber.isNullOrBlank()),
                    "termsAccepted" to (signupMeta?.termsAccepted ?: false),
                    "membershipTier" to "FREE",
                    "creditsBalance" to 0L,
                    "status" to "ACTIVE",
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                ref.update(
                    mapOf(
                        "emailVerified" to (currentUser?.isEmailVerified == true),
                        "phoneVerified" to (!currentUser?.phoneNumber.isNullOrBlank()),
                        "lastLoginAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncVerificationFlags(uid: String, emailVerified: Boolean): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user mismatch." }
            db.collection("users").document(uid).update(
                mapOf(
                    "emailVerified" to emailVerified,
                    "phoneVerified" to (!auth.currentUser?.phoneNumber.isNullOrBlank()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Checks username validity + live availability in `/usernames/{normalized}`.
     * Returns Result.success(true) when available, Result.success(false) when taken.
     */
    suspend fun checkUsernameAvailability(rawUsername: String, currentUid: String? = auth.currentUser?.uid): Result<Boolean> {
        val normalized = AuthValidation.normalizeUsername(rawUsername)
        val validation = AuthValidation.validateUsername(normalized)
        if (!validation.isValid) {
            return Result.failure(IllegalArgumentException(validation.error ?: "Invalid username."))
        }
        return try {
            val snap = db.collection("usernames").document(normalized).get().await()
            if (!snap.exists()) {
                Result.success(true)
            } else {
                val owner = snap.getString("userId")
                Result.success(currentUid != null && owner == currentUid)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "usernames/$normalized")
            Result.failure(e)
        }
    }

    suspend fun saveProfileWizard(
        uid: String,
        handle: String,
        displayName: String,
        archetype: String,
        bio: String,
        photoUrl: String? = null,
        avatarId: String = "celestial_01",
        profileTheme: String = "MIDNIGHT_VIOLET",
        interests: List<String> = emptyList(),
        profileVisibility: String = "PUBLIC",
        friendRequestPreference: String = "EVERYONE",
        discoveryEnabled: Boolean = true,
        ageVerified: Boolean? = null,
        ageGroup: String? = null,
        termsAccepted: Boolean? = null
    ): Result<Unit> {
        val cleanHandle = AuthValidation.normalizeUsername(handle)
        val handleCheck = AuthValidation.validateUsername(cleanHandle)
        if (!handleCheck.isValid) {
            return Result.failure(IllegalArgumentException(handleCheck.error ?: "Invalid username."))
        }
        val cleanName = displayName.trim().take(60)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Display name is required."))
        }
        val cleanBio = bio.trim().take(240)
        val cleanArchetype = archetype.trim().take(40).ifEmpty { "Explorer" }
        val safeVisibility = if (profileVisibility in listOf("PUBLIC", "FRIENDS_ONLY", "PRIVATE")) profileVisibility else "PUBLIC"
        val safeFriendPref = if (friendRequestPreference in listOf("EVERYONE", "FRIENDS_OF_FRIENDS", "NOBODY")) friendRequestPreference else "EVERYONE"
        val safeInterests = interests.map { it.trim().take(40) }.filter { it.isNotEmpty() }.distinct().take(15)

        val userPath = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user mismatch." }

            val userRef = db.collection("users").document(uid)
            val profileRef = db.collection("user_profiles").document(uid)
            val newUsernameRef = db.collection("usernames").document(cleanHandle)

            db.runTransaction { tx ->
                val existingProfileSnap = tx.get(profileRef)
                val existingHandle = existingProfileSnap.getString("handle")?.let { AuthValidation.normalizeUsername(it) }
                val handleChanging = existingProfileSnap.exists() && existingHandle != null && existingHandle != cleanHandle

                if (handleChanging) {
                    val lastChanged = existingProfileSnap.getTimestamp("usernameChangedAt")?.toDate()?.time
                    if (!AuthValidation.canChangeUsername(lastChanged)) {
                        val daysLeft = AuthValidation.daysUntilUsernameChange(lastChanged)
                        throw IllegalStateException("Username can be changed again in $daysLeft day(s).")
                    }
                }

                val newUsernameSnap = tx.get(newUsernameRef)
                if (newUsernameSnap.exists() && newUsernameSnap.getString("userId") != uid) {
                    throw IllegalStateException("Username @$cleanHandle is already taken. Choose another.")
                }

                if (!newUsernameSnap.exists()) {
                    tx.set(
                        newUsernameRef,
                        mapOf(
                            "userId" to uid,
                            "username" to cleanHandle,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (handleChanging && existingHandle != null && existingHandle.length >= 3) {
                    tx.delete(db.collection("usernames").document(existingHandle))
                }

                val resolvedPhoto = photoUrl?.take(500) ?: auth.currentUser?.photoUrl?.toString()?.take(500)
                if (!existingProfileSnap.exists()) {
                    val createPayload = mapOf(
                        "userId" to uid,
                        "handle" to cleanHandle,
                        "displayName" to cleanName,
                        "bio" to cleanBio,
                        "archetype" to cleanArchetype,
                        "photoUrl" to resolvedPhoto,
                        "avatarId" to avatarId.take(60),
                        "profileTheme" to profileTheme.take(40),
                        "interests" to safeInterests,
                        "profileVisibility" to safeVisibility,
                        "friendRequestPreference" to safeFriendPref,
                        "discoveryEnabled" to (safeVisibility == "PUBLIC" && discoveryEnabled),
                        "xp" to 0L,
                        "level" to 1L,
                        "usernameChangedAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    tx.set(profileRef, createPayload)
                } else {
                    val updateMap = mutableMapOf<String, Any>(
                        "handle" to cleanHandle,
                        "displayName" to cleanName,
                        "bio" to cleanBio,
                        "archetype" to cleanArchetype,
                        "avatarId" to avatarId.take(60),
                        "profileTheme" to profileTheme.take(40),
                        "interests" to safeInterests,
                        "profileVisibility" to safeVisibility,
                        "friendRequestPreference" to safeFriendPref,
                        "discoveryEnabled" to (safeVisibility == "PUBLIC" && discoveryEnabled),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (resolvedPhoto != null) updateMap["photoUrl"] = resolvedPhoto
                    if (handleChanging) updateMap["usernameChangedAt"] = FieldValue.serverTimestamp()
                    tx.update(profileRef, updateMap)
                }

                val userUpdates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "profileCompleted" to true,
                    "onboardingCompleted" to true,
                    "emailVerified" to (auth.currentUser?.isEmailVerified == true),
                    "phoneVerified" to (!auth.currentUser?.phoneNumber.isNullOrBlank()),
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (resolvedPhoto != null) userUpdates["photoUrl"] = resolvedPhoto
                if (ageVerified != null) userUpdates["ageVerified"] = ageVerified
                if (ageGroup != null && ageGroup in listOf("13_17", "18_PLUS")) userUpdates["ageGroup"] = ageGroup
                if (termsAccepted != null) userUpdates["termsAccepted"] = termsAccepted
                tx.update(userRef, userUpdates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun completeProfileSetup(
        uid: String,
        handle: String,
        displayName: String,
        archetype: String,
        bio: String
    ): Result<Unit> = saveProfileWizard(
        uid = uid,
        handle = handle,
        displayName = displayName,
        archetype = archetype,
        bio = bio
    )

    suspend fun updateProfilePhoto(uid: String, photoUrl: String): Result<Unit> = try {
        val activeUid = requireUserId()
        check(activeUid == uid) { "Signed-in user mismatch." }
        val clean = photoUrl.trim().take(500)
        val batch = db.batch()
        batch.update(
            db.collection("user_profiles").document(uid),
            mapOf("photoUrl" to clean, "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.update(
            db.collection("users").document(uid),
            mapOf("photoUrl" to clean, "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "user_profiles/$uid")
        Result.failure(e)
    }

    suspend fun deleteMyAccountData(uid: String, currentHandle: String?): Result<Unit> {
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user mismatch." }
            val batch = db.batch()
            if (!currentHandle.isNullOrBlank()) {
                val clean = AuthValidation.normalizeUsername(currentHandle)
                if (clean.length >= 3) {
                    batch.delete(db.collection("usernames").document(clean))
                }
            }
            batch.delete(db.collection("user_profiles").document(uid))
            batch.delete(db.collection("users").document(uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- DISCOVER & UNIVERSE STREAMS (Query-aligned with firestore.rules) ---
    fun observePublicWorlds(uid: String): Flow<List<VirtualWorld>> =
        db.collection("virtual_worlds")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { it.toObjects(VirtualWorld::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, "virtual_worlds")

    fun observeMyWorlds(uid: String): Flow<List<VirtualWorld>> =
        db.collection("virtual_worlds")
            .whereEqualTo("ownerId", uid)
            .snapshots()
            .map { it.toObjects(VirtualWorld::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, "virtual_worlds")

    fun observePublicCharacters(uid: String): Flow<List<AiCharacter>> =
        db.collection("ai_characters")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { it.toObjects(AiCharacter::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, "ai_characters")

    fun observeMyAiCreations(uid: String): Flow<List<AiCreation>> =
        db.collection("ai_creations")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { it.toObjects(AiCreation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, "ai_creations")

    fun observeActiveMissions(uid: String): Flow<List<Mission>> =
        db.collection("missions")
            .whereEqualTo("status", "ACTIVE")
            .snapshots()
            .map { it.toObjects(Mission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, "missions")

    fun observeActiveMysteryCases(uid: String): Flow<List<MysteryCase>> =
        db.collection("mystery_cases")
            .whereEqualTo("status", "ACTIVE")
            .snapshots()
            .map { it.toObjects(MysteryCase::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, "mystery_cases")

    fun observeMarketplace(uid: String): Flow<List<MarketplaceListing>> =
        db.collection("marketplace")
            .whereEqualTo("status", "ACTIVE")
            .snapshots()
            .map { it.toObjects(MarketplaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, "marketplace")

    fun observeLiveEvents(uid: String): Flow<List<LiveEvent>> =
        db.collection("live_events")
            .snapshots()
            .map { it.toObjects(LiveEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, "live_events")

    fun observeMyNotifications(uid: String): Flow<List<NotificationItem>> =
        db.collection("notifications")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { it.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, "notifications")

    fun observeMyAvatars(uid: String): Flow<List<AvatarConfig>> =
        db.collection("avatars")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { it.toObjects(AvatarConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, "avatars")

    fun observeMyCreatorItems(uid: String): Flow<List<CreatorItem>> =
        db.collection("creator_items")
            .whereEqualTo("ownerId", uid)
            .snapshots()
            .map { it.toObjects(CreatorItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, "creator_items")

    // --- USER MUTATIONS ---
    suspend fun saveWorld(
        title: String,
        theme: String,
        description: String,
        atmosphere: String = "",
        visibility: String = "PUBLIC"
    ): Result<String> {
        val docRef = db.collection("virtual_worlds").document()
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            val cleanTheme = theme.trim().take(40).ifEmpty { "Cosmic" }
            val cleanDesc = description.trim().take(600)
            require(cleanTitle.length >= 2) { "World title must be at least 2 characters." }
            require(cleanDesc.length >= 4) { "Description must be at least 4 characters." }
            val payload = mapOf(
                "ownerId" to uid,
                "title" to cleanTitle,
                "theme" to cleanTheme,
                "description" to cleanDesc,
                "atmosphere" to atmosphere.trim().take(120).takeIf { it.isNotEmpty() },
                "visibility" to if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC",
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveAiCreation(
        creationType: String,
        prompt: String,
        title: String,
        summary: String,
        details: String,
        modelName: String
    ): Result<String> {
        val docRef = db.collection("ai_creations").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "creationType" to creationType.uppercase().take(20),
                "prompt" to prompt.trim().take(1000).ifEmpty { "Custom prompt" },
                "title" to title.trim().take(120),
                "summary" to summary.trim().take(1500),
                "details" to details.trim().take(4000).takeIf { it.isNotEmpty() },
                "modelName" to modelName.trim().take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveAiCharacter(
        name: String,
        archetype: String,
        personality: String,
        greeting: String,
        visibility: String = "PUBLIC"
    ): Result<String> {
        val docRef = db.collection("ai_characters").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "name" to name.trim().take(60),
                "archetype" to archetype.trim().take(60),
                "personality" to personality.trim().take(400),
                "greeting" to greeting.trim().take(300),
                "visibility" to if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createMission(
        title: String,
        description: String,
        category: String,
        difficulty: String,
        rewardXp: Long,
        rewardCredits: Long
    ): Result<String> {
        val docRef = db.collection("missions").document()
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "Mission title must be at least 2 characters." }
            require(description.trim().length >= 4) { "Description must be at least 4 characters." }
            val safeDifficulty = if (difficulty in listOf("INITIATE", "VANGUARD", "APEX", "MYTHIC")) difficulty else "INITIATE"
            val payload = mapOf(
                "ownerId" to uid,
                "title" to title.trim().take(100),
                "description" to description.trim().take(500),
                "category" to category.trim().take(40).ifEmpty { "Explorer" },
                "difficulty" to safeDifficulty,
                "rewardXp" to rewardXp.coerceIn(0L, 100000L),
                "rewardCredits" to rewardCredits.coerceIn(0L, 100000L),
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitCreatorItem(
        title: String,
        category: String,
        description: String,
        priceCredits: Long
    ): Result<String> {
        val docRef = db.collection("creator_items").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "ownerId" to uid,
                "title" to title.trim().take(80),
                "category" to category.trim().take(40).ifEmpty { "Wearable" },
                "description" to description.trim().take(500),
                "priceCredits" to priceCredits.coerceIn(0L, 1000000L),
                "status" to "SUBMITTED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveAvatar(
        name: String,
        style: String,
        accentHex: String
    ): Result<String> {
        val docRef = db.collection("avatars").document()
        return try {
            val uid = requireUserId()
            val safeHex = if (accentHex.matches(Regex("^#[0-9A-Fa-f]{6}$"))) accentHex else "#8B5CF6"
            val payload = mapOf(
                "userId" to uid,
                "name" to name.trim().take(60),
                "style" to style.trim().take(40),
                "accentHex" to safeHex,
                "selected" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update(mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String
    ): Result<String> {
        val docRef = db.collection("reports").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "reporterId" to uid,
                "targetType" to targetType.trim().take(40),
                "targetId" to targetId.trim().take(128),
                "reason" to reason.trim().take(120),
                "details" to details.trim().take(600).takeIf { it.isNotEmpty() },
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- SOCIAL, FRIENDS, LEADERBOARD & REAL-TIME CHAT ---
    fun observePublicProfiles(uid: String): Flow<List<UserProfile>> =
        db.collection("user_profiles")
            .whereEqualTo("profileVisibility", "PUBLIC")
            .snapshots()
            .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, "user_profiles")

    fun observeMyFriendships(uid: String): Flow<List<Friendship>> =
        db.collection("friendships")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { it.toObjects(Friendship::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, "friendships")

    suspend fun sendFriendRequest(recipientId: String): Result<String> {
        val docRef = db.collection("friendships").document()
        return try {
            val uid = requireUserId()
            require(recipientId.isNotBlank() && recipientId != uid) { "Invalid recipient." }
            val payload = mapOf(
                "requesterId" to uid,
                "recipientId" to recipientId,
                "memberUids" to listOf(uid, recipientId),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateFriendshipStatus(friendshipId: String, status: String): Result<Unit> {
        val path = "friendships/$friendshipId"
        return try {
            requireUserId()
            val safeStatus = if (status in listOf("ACCEPTED", "BLOCKED")) status else "ACCEPTED"
            db.collection("friendships").document(friendshipId)
                .update(mapOf("status" to safeStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMyConversations(uid: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { it.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(uid, "conversations")

    fun observeConversationMessages(uid: String, conversationId: String): Flow<List<ChatMessage>> =
        db.collection("conversations").document(conversationId).collection("messages")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .logFirestoreErrors(uid, "conversations/$conversationId/messages")

    suspend fun createConversation(title: String, otherUid: String): Result<String> {
        val docRef = db.collection("conversations").document()
        return try {
            val uid = requireUserId()
            val members = listOf(uid, otherUid).distinct()
            val payload = mapOf(
                "title" to title.trim().take(100).ifEmpty { "Direct Link" },
                "memberUids" to members,
                "lastMessage" to "Conversation created",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversationId: String,
        memberUids: List<String>,
        body: String
    ): Result<String> {
        val cleanBody = body.trim().take(2000)
        if (cleanBody.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
        val convRef = db.collection("conversations").document(conversationId)
        val msgRef = convRef.collection("messages").document()
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "conversationId" to conversationId,
                    "senderId" to uid,
                    "memberUids" to memberUids,
                    "body" to cleanBody,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                convRef,
                mapOf(
                    "lastMessage" to cleanBody.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun completeMission(missionId: String): Result<Unit> {
        val path = "missions/$missionId"
        return try {
            requireUserId()
            db.collection("missions").document(missionId)
                .update(mapOf("status" to "COMPLETED", "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
