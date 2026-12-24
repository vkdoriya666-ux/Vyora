package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminRole
import com.example.data.model.AdminUser
import com.example.data.model.AppSetting
import com.example.data.model.CreatorItem
import com.example.data.model.CreatorWorld
import com.example.data.model.FeatureFlag
import com.example.data.model.LiveEvent
import com.example.data.model.MarketplaceListing
import com.example.data.model.Membership
import com.example.data.model.Mission
import com.example.data.model.ModerationReport
import com.example.data.model.MysteryCase
import com.example.data.model.OrderRequest
import com.example.data.model.SocialPost
import com.example.data.model.TransactionRecord
import com.example.data.model.UserAccount
import com.example.data.model.UserAppeal
import com.example.data.model.VirtualWorld
import com.example.data.model.WorldCategory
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

private const val BOOTSTRAP_ADMIN_EMAIL = "vkdoriya666@gmail.com"

class VyoraAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    suspend fun verifyAdminRole(): Result<AdminRole?> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Authentication required."))
        return try {
            // 1. Check trusted admin_users/{uid} record in Firestore
            val doc = db.collection("admin_users").document(user.uid).get().await()
            if (doc.exists()) {
                val status = doc.getString("status")
                val role = AdminRole.fromRaw(doc.getString("role"))
                if (status == "ACTIVE" && role != null) {
                    return Result.success(role)
                }
            }
            // 2. Check verified bootstrap Super Admin email (mirrored in firestore.rules)
            if (user.isEmailVerified && user.email == BOOTSTRAP_ADMIN_EMAIL) {
                return Result.success(AdminRole.SUPER_ADMIN)
            }
            Result.success(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admin_users/${user.uid}")
            Result.failure(e)
        }
    }

    private fun <T> Flow<List<T>>.guard(path: String): Flow<List<T>> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            handleFirestoreError(fsError ?: error, OperationType.LIST, path)
            throw error
        }

    fun observeAllUsers(): Flow<List<UserAccount>> =
        db.collection("users").snapshots()
            .map { it.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("users")

    fun observeReports(): Flow<List<ModerationReport>> =
        db.collection("reports").snapshots()
            .map { it.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("reports")

    fun observeMemberships(): Flow<List<Membership>> =
        db.collection("memberships").snapshots()
            .map { it.toObjects(Membership::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("memberships")

    fun observeTransactions(): Flow<List<TransactionRecord>> =
        db.collection("transactions").snapshots()
            .map { it.toObjects(TransactionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("transactions")

    fun observeOrderRequests(): Flow<List<OrderRequest>> =
        db.collection("order_requests").snapshots()
            .map { snap ->
                snap.toObjects(OrderRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .guard("order_requests")

    fun observeMarketplaceAll(): Flow<List<MarketplaceListing>> =
        db.collection("marketplace").snapshots()
            .map { it.toObjects(MarketplaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("marketplace")

    fun observeCreatorItems(): Flow<List<CreatorItem>> =
        db.collection("creator_items").snapshots()
            .map { it.toObjects(CreatorItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("creator_items")

    fun observeLiveEvents(): Flow<List<LiveEvent>> =
        db.collection("live_events").snapshots()
            .map { it.toObjects(LiveEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("live_events")

    fun observeMissions(): Flow<List<Mission>> =
        db.collection("missions").snapshots()
            .map { it.toObjects(Mission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("missions")

    fun observeMysteryCases(): Flow<List<MysteryCase>> =
        db.collection("mystery_cases").snapshots()
            .map { it.toObjects(MysteryCase::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("mystery_cases")

    fun observeAdminUsers(): Flow<List<AdminUser>> =
        db.collection("admin_users").snapshots()
            .map { it.toObjects(AdminUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("admin_users")

    fun observeAuditLogs(): Flow<List<AdminAuditLog>> =
        db.collection("admin_audit_logs").snapshots()
            .map { it.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("admin_audit_logs")

    fun observeAppSettings(): Flow<List<AppSetting>> =
        db.collection("app_settings").snapshots()
            .map { it.toObjects(AppSetting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("app_settings")

    fun observeFeatureFlags(): Flow<List<FeatureFlag>> =
        db.collection("feature_flags").snapshots()
            .map { it.toObjects(FeatureFlag::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guard("feature_flags")

    fun observeAllPosts(): Flow<List<SocialPost>> =
        db.collection("posts").snapshots()
            .map { snap ->
                snap.toObjects(SocialPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .guard("posts")

    fun observeAppeals(): Flow<List<UserAppeal>> =
        db.collection("appeals").snapshots()
            .map { snap ->
                snap.toObjects(UserAppeal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .guard("appeals")

    fun observeAllWorlds(): Flow<List<VirtualWorld>> =
        db.collection("virtual_worlds").snapshots()
            .map { snap ->
                snap.toObjects(VirtualWorld::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.visitCount }
            }
            .guard("virtual_worlds")

    fun observeAllCreatorWorlds(): Flow<List<CreatorWorld>> =
        db.collection("creator_worlds").snapshots()
            .map { snap ->
                snap.toObjects(CreatorWorld::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .guard("creator_worlds")

    fun observeWorldCategories(): Flow<List<WorldCategory>> =
        db.collection("world_categories").snapshots()
            .map { snap ->
                snap.toObjects(WorldCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .guard("world_categories")

    fun observeAllVisits(): Flow<List<WorldVisit>> =
        db.collection("world_visits").snapshots()
            .map { snap ->
                snap.toObjects(WorldVisit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .guard("world_visits")

    private suspend fun writeAuditLog(
        actorRole: AdminRole,
        action: String,
        targetType: String,
        targetId: String,
        summary: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        val docRef = db.collection("admin_audit_logs").document()
        val payload = mapOf(
            "actorId" to uid,
            "actorRole" to actorRole.name,
            "action" to action.take(80),
            "targetType" to targetType.take(60),
            "targetId" to targetId.take(128),
            "summary" to summary.take(500),
            "createdAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
    }

    suspend fun updateReportStatus(
        actorRole: AdminRole,
        reportId: String,
        newStatus: String
    ): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            db.collection("reports").document(reportId)
                .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            writeAuditLog(actorRole, "UPDATE_REPORT", "report", reportId, "Changed status to $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserStatus(
        actorRole: AdminRole,
        targetUid: String,
        newStatus: String
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            db.collection("users").document(targetUid)
                .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            writeAuditLog(actorRole, "UPDATE_USER_STATUS", "user", targetUid, "Set user status to $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createLiveEvent(
        actorRole: AdminRole,
        title: String,
        description: String,
        category: String,
        status: String
    ): Result<String> {
        val docRef = db.collection("live_events").document()
        return try {
            val uid = auth.currentUser?.uid ?: throw IllegalStateException("Auth required.")
            val payload = mapOf(
                "title" to title.trim().take(100),
                "description" to description.trim().take(600),
                "category" to category.trim().take(40).ifEmpty { "Summit" },
                "status" to if (status in listOf("SCHEDULED", "LIVE", "ENDED")) status else "SCHEDULED",
                "hostId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            writeAuditLog(actorRole, "CREATE_LIVE_EVENT", "live_event", docRef.id, "Created event '$title'")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createMysteryCase(
        actorRole: AdminRole,
        title: String,
        synopsis: String,
        difficulty: String,
        rewardXp: Long,
        clueCount: Long
    ): Result<String> {
        val docRef = db.collection("mystery_cases").document()
        return try {
            val safeDiff = if (difficulty in listOf("INITIATE", "VANGUARD", "APEX", "MYTHIC")) difficulty else "VANGUARD"
            val payload = mapOf(
                "title" to title.trim().take(100),
                "synopsis" to synopsis.trim().take(600),
                "difficulty" to safeDiff,
                "rewardXp" to rewardXp.coerceIn(0L, 100000L),
                "clueCount" to clueCount.coerceIn(1L, 50L),
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            writeAuditLog(actorRole, "CREATE_MYSTERY", "mystery_case", docRef.id, "Published mystery '$title'")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertFeatureFlag(
        actorRole: AdminRole,
        key: String,
        label: String,
        description: String,
        enabled: Boolean
    ): Result<Unit> {
        val cleanKey = key.trim().lowercase().replace(Regex("[^a-z0-9_]"), "_").take(64)
        val path = "feature_flags/$cleanKey"
        return try {
            val uid = auth.currentUser?.uid ?: throw IllegalStateException("Auth required.")
            db.collection("feature_flags").document(cleanKey).set(
                mapOf(
                    "label" to label.trim().take(80),
                    "description" to description.trim().take(300),
                    "enabled" to enabled,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(actorRole, "TOGGLE_FLAG", "feature_flag", cleanKey, "Set $cleanKey=$enabled")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendSystemNotification(
        actorRole: AdminRole,
        recipientUid: String,
        title: String,
        body: String,
        category: String
    ): Result<String> {
        val docRef = db.collection("notifications").document()
        return try {
            val payload = mapOf(
                "userId" to recipientUid.trim().take(128),
                "title" to title.trim().take(100),
                "body" to body.trim().take(400),
                "category" to category.trim().take(40).ifEmpty { "SYSTEM" },
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            writeAuditLog(actorRole, "SEND_NOTIFICATION", "notification", docRef.id, "Sent notification to $recipientUid")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun approveCreatorItemToMarketplace(
        actorRole: AdminRole,
        item: CreatorItem
    ): Result<Unit> {
        val listingRef = db.collection("marketplace").document()
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("creator_items").document(item.id),
                mapOf("status" to "APPROVED", "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                listingRef,
                mapOf(
                    "sellerId" to item.ownerId,
                    "title" to item.title,
                    "category" to item.category,
                    "description" to item.description,
                    "priceCredits" to item.priceCredits,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            writeAuditLog(actorRole, "APPROVE_MARKET_ITEM", "creator_item", item.id, "Published '${item.title}' to marketplace")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "creator_items/${item.id}")
            Result.failure(e)
        }
    }

    suspend fun hideOrRestorePost(
        actorRole: AdminRole,
        postId: String,
        newStatus: String
    ): Result<Unit> {
        val safeStatus = if (newStatus in listOf("ACTIVE", "HIDDEN")) newStatus else "HIDDEN"
        val path = "posts/$postId"
        return try {
            db.collection("posts").document(postId)
                .update(mapOf("status" to safeStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            writeAuditLog(
                actorRole,
                if (safeStatus == "HIDDEN") "HIDE_POST" else "RESTORE_POST",
                "post",
                postId,
                "Set post status to $safeStatus"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveAppeal(
        actorRole: AdminRole,
        appealId: String,
        newStatus: String,
        note: String
    ): Result<Unit> {
        val safeStatus = if (newStatus in listOf("APPROVED", "REJECTED")) newStatus else "REJECTED"
        val path = "appeals/$appealId"
        return try {
            db.collection("appeals").document(appealId)
                .update(
                    mapOf(
                        "status" to safeStatus,
                        "resolutionNote" to note.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            writeAuditLog(actorRole, "RESOLVE_APPEAL", "appeal", appealId, "Marked appeal $safeStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertWorldCategory(
        actorRole: AdminRole,
        key: String,
        name: String,
        zoneKey: String,
        description: String,
        accentHex: String,
        enabled: Boolean,
        sortOrder: Long
    ): Result<Unit> {
        val cleanKey = key.trim().lowercase().replace(Regex("[^a-z0-9_]"), "_").take(64)
        val path = "world_categories/$cleanKey"
        return try {
            val uid = auth.currentUser?.uid ?: throw IllegalStateException("Auth required.")
            db.collection("world_categories").document(cleanKey).set(
                mapOf(
                    "name" to name.trim().take(60),
                    "zoneKey" to zoneKey.trim().take(40),
                    "description" to description.trim().take(300),
                    "accentHex" to accentHex.trim().take(12).ifEmpty { "#22D3EE" },
                    "enabled" to enabled,
                    "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(actorRole, "UPSERT_WORLD_CATEGORY", "world_category", cleanKey, "Configured category '$name'")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWorldModeration(
        actorRole: AdminRole,
        worldId: String,
        updates: Map<String, Any>,
        auditAction: String,
        summary: String
    ): Result<Unit> {
        val path = "virtual_worlds/$worldId"
        return try {
            val payload = updates.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("virtual_worlds").document(worldId).update(payload).await()
            writeAuditLog(actorRole, auditAction, "virtual_world", worldId, summary)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCreatorWorldAdminStatus(
        actorRole: AdminRole,
        worldId: String,
        status: String,
        featured: Boolean
    ): Result<Unit> {
        val path = "creator_worlds/$worldId"
        return try {
            db.collection("creator_worlds").document(worldId).update(
                mapOf(
                    "status" to status,
                    "featured" to featured,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(actorRole, "MODERATE_CREATOR_WORLD", "creator_world", worldId, "Set status=$status, featured=$featured")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun fulfillOrderRequest(
        actorRole: AdminRole,
        order: OrderRequest,
        note: String = "Verified and fulfilled"
    ): Result<Unit> {
        val path = "order_requests/${order.id}"
        return try {
            val cleanNote = note.trim().take(240).ifEmpty { "Verified and fulfilled" }
            val orderRef = db.collection("order_requests").document(order.id)
            val userRef = db.collection("users").document(order.userId)
            val txRef = db.collection("transactions").document(order.id)
            val notifRef = db.collection("notifications").document()

            db.runTransaction { transaction ->
                val orderSnap = transaction.get(orderRef)
                val currentStatus = orderSnap.getString("status") ?: ""
                check(currentStatus == "PENDING_VERIFICATION") {
                    "Order is already ${currentStatus.ifBlank { "processed" }}."
                }
                val userSnap = transaction.get(userRef)
                val currentCredits = userSnap.getLong("creditsBalance") ?: 0L
                val memberRef = db.collection("memberships").document(order.userId)
                val existingMember = if (order.kind == "MEMBERSHIP") transaction.get(memberRef) else null

                when (order.kind) {
                    "CREDITS" -> {
                        val grant = com.example.data.model.OrderFulfillmentHelper.resolveCreditsToGrant(order)
                        check(grant > 0L) { "Invalid credit pack amount." }
                        transaction.update(
                            userRef,
                            mapOf(
                                "creditsBalance" to (currentCredits + grant),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    "MEMBERSHIP" -> {
                        val tier = com.example.data.model.OrderFulfillmentHelper.resolveMembershipTier(order.itemId)
                        transaction.update(
                            userRef,
                            mapOf(
                                "membershipTier" to tier,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        if (existingMember?.exists() == true) {
                            transaction.update(
                                memberRef,
                                mapOf(
                                    "tier" to tier,
                                    "status" to "ACTIVE",
                                    "provider" to "VYORA_VERIFIED",
                                    "productId" to order.itemId.take(64),
                                    "verified" to true,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        } else {
                            transaction.set(
                                memberRef,
                                mapOf(
                                    "userId" to order.userId,
                                    "tier" to tier,
                                    "status" to "ACTIVE",
                                    "provider" to "VYORA_VERIFIED",
                                    "productId" to order.itemId.take(64),
                                    "verified" to true,
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                    "MARKETPLACE" -> {
                        val newCredits = com.example.data.model.OrderFulfillmentHelper
                            .computeNewCreditsAfterPurchase(currentCredits, order.priceCredits)
                            ?: error("User has insufficient credits (${currentCredits} CR < ${order.priceCredits} CR).")
                        if (order.priceCredits > 0L) {
                            transaction.update(
                                userRef,
                                mapOf(
                                    "creditsBalance" to newCredits,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        val ownedRef = db.collection("owned_items").document("${order.userId}_${order.itemId}")
                        transaction.set(
                            ownedRef,
                            mapOf(
                                "userId" to order.userId,
                                "itemId" to order.itemId,
                                "title" to order.itemTitle.take(100),
                                "category" to order.itemCategory.take(40).ifEmpty { "Collectible" },
                                "priceCredits" to order.priceCredits.coerceAtLeast(0L),
                                "equipped" to false,
                                "acquiredAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                transaction.update(
                    orderRef,
                    mapOf(
                        "status" to "FULFILLED",
                        "fulfillmentNote" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val txKind = when (order.kind) {
                    "MEMBERSHIP" -> "SUBSCRIPTION"
                    "CREDITS" -> "CREDITS"
                    else -> "PURCHASE"
                }
                transaction.set(
                    txRef,
                    mapOf(
                        "userId" to order.userId,
                        "kind" to txKind,
                        "amountCents" to order.amountCents.coerceAtLeast(0L),
                        "currency" to order.currency.uppercase().take(3).ifBlank { "USD" },
                        "provider" to "VYORA_VERIFIED",
                        "status" to "SUCCEEDED",
                        "referenceId" to order.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                val notifCategory = if (order.kind == "MEMBERSHIP") "MEMBERSHIP" else "MARKETPLACE"
                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to order.userId,
                        "title" to "Order Fulfilled",
                        "body" to "${order.itemTitle} has been verified and activated on your account.",
                        "category" to notifCategory,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            writeAuditLog(actorRole, "FULFILL_ORDER", "order_request", order.id, "Atomically fulfilled ${order.kind}: ${order.itemTitle}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectOrderRequest(
        actorRole: AdminRole,
        order: OrderRequest,
        note: String = "Verification unsuccessful"
    ): Result<Unit> {
        val path = "order_requests/${order.id}"
        return try {
            val cleanNote = note.trim().take(240).ifEmpty { "Verification unsuccessful" }
            db.collection("order_requests").document(order.id).update(
                mapOf(
                    "status" to "REJECTED",
                    "fulfillmentNote" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(actorRole, "REJECT_ORDER", "order_request", order.id, "Rejected ${order.kind}: ${order.itemTitle}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
