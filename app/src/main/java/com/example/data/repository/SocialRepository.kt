package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.Friendship
import com.example.data.model.PostComment
import com.example.data.model.PostLike
import com.example.data.model.SavedPost
import com.example.data.model.SocialPost
import com.example.data.model.UserAppeal
import com.example.data.model.UserBlock
import com.example.data.model.UserPresence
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

class SocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Sign in required.")

    private fun deterministicPairId(a: String, b: String): String =
        if (a <= b) "${a}_${b}" else "${b}_${a}"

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

    // --- PRESENCE (Real lifecycle-backed online/offline) ---
    fun observeVisiblePresence(uid: String): Flow<List<UserPresence>> =
        db.collection("user_presence")
            .whereEqualTo("showPresence", true)
            .snapshots()
            .map { it.toObjects(UserPresence::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardStream(uid, "user_presence")

    suspend fun updatePresence(online: Boolean, showPresence: Boolean = true): Result<Unit> = try {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        db.collection("user_presence").document(uid).set(
            mapOf(
                "userId" to uid,
                "online" to online,
                "showPresence" to showPresence,
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- BLOCKS ---
    fun observeMyBlocks(uid: String): Flow<List<UserBlock>> =
        db.collection("user_blocks")
            .whereEqualTo("blockerId", uid)
            .snapshots()
            .map { it.toObjects(UserBlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardStream(uid, "user_blocks")

    suspend fun blockUser(blockedUid: String): Result<Unit> {
        val uid = requireUid()
        if (blockedUid.isBlank() || blockedUid == uid) {
            return Result.failure(IllegalArgumentException("Cannot block yourself."))
        }
        val blockId = "${uid}_${blockedUid}"
        val pairId = deterministicPairId(uid, blockedUid)
        return try {
            val batch = db.batch()
            batch.set(
                db.collection("user_blocks").document(blockId),
                mapOf(
                    "blockerId" to uid,
                    "blockedId" to blockedUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            // Remove existing friendship cleanly if present
            val frRef = db.collection("friendships").document(pairId)
            val frSnap = frRef.get().await()
            if (frSnap.exists()) {
                batch.delete(frRef)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "user_blocks/$blockId")
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> = try {
        val uid = requireUid()
        db.collection("user_blocks").document("${uid}_${blockedUid}").delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "user_blocks/${blockedUid}")
        Result.failure(e)
    }

    // --- FRIEND REQUEST SYSTEM (Atomic, duplicate-proof, block-aware) ---
    suspend fun sendFriendRequest(recipientId: String, senderName: String): Result<String> {
        val uid = requireUid()
        if (recipientId.isBlank() || recipientId == uid) {
            return Result.failure(IllegalArgumentException("You cannot send a friend request to yourself."))
        }
        val pairId = deterministicPairId(uid, recipientId)
        val frRef = db.collection("friendships").document(pairId)
        val myBlockRef = db.collection("user_blocks").document("${uid}_${recipientId}")
        val theirBlockRef = db.collection("user_blocks").document("${recipientId}_${uid}")
        return try {
            db.runTransaction { tx ->
                if (tx.get(myBlockRef).exists() || tx.get(theirBlockRef).exists()) {
                    throw IllegalStateException("Cannot send a request because one of you has blocked the other.")
                }
                val existing = tx.get(frRef)
                if (existing.exists()) {
                    val status = existing.getString("status")
                    if (status == "PENDING") throw IllegalStateException("A friend request is already pending.")
                    if (status == "ACCEPTED") throw IllegalStateException("You are already friends.")
                }
                tx.set(
                    frRef,
                    mapOf(
                        "requesterId" to uid,
                        "recipientId" to recipientId,
                        "memberUids" to listOf(uid, recipientId),
                        "status" to "PENDING",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            sendSocialNotification(
                recipientUid = recipientId,
                title = "New Friend Request",
                body = "${senderName.ifBlank { "An explorer" }} sent you a friend request.",
                category = "SOCIAL"
            )
            Result.success(pairId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friendships/$pairId")
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(friendship: Friendship, acceptorName: String): Result<Unit> = try {
        requireUid()
        db.collection("friendships").document(friendship.id).update(
            mapOf("status" to "ACCEPTED", "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        sendSocialNotification(
            recipientUid = friendship.requesterId,
            title = "Friend Request Accepted",
            body = "${acceptorName.ifBlank { "An explorer" }} accepted your friend request.",
            category = "SOCIAL"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "friendships/${friendship.id}")
        Result.failure(e)
    }

    suspend fun removeOrCancelFriendship(friendshipId: String): Result<Unit> = try {
        requireUid()
        db.collection("friendships").document(friendshipId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "friendships/$friendshipId")
        Result.failure(e)
    }

    // --- DIRECT & GROUP CHAT ---
    suspend fun createOrGetDirectConversation(title: String, otherUid: String): Result<String> {
        val uid = requireUid()
        if (otherUid.isBlank() || otherUid == uid) {
            return Result.failure(IllegalArgumentException("Select another explorer."))
        }
        val convId = "dm_${deterministicPairId(uid, otherUid)}"
        val ref = db.collection("conversations").document(convId)
        return try {
            val existing = ref.get().await()
            if (!existing.exists()) {
                val myBlock = db.collection("user_blocks").document("${uid}_${otherUid}").get().await()
                val theirBlock = db.collection("user_blocks").document("${otherUid}_${uid}").get().await()
                if (myBlock.exists() || theirBlock.exists()) {
                    return Result.failure(IllegalStateException("Cannot message a blocked user."))
                }
                ref.set(
                    mapOf(
                        "title" to title.trim().take(100).ifEmpty { "Direct Link" },
                        "type" to "DIRECT",
                        "memberUids" to listOf(uid, otherUid).distinct(),
                        "adminUids" to listOf(uid, otherUid).distinct(),
                        "typingUids" to emptyList<String>(),
                        "lastMessage" to "Conversation started",
                        "lastSenderId" to uid,
                        "lastReadBy" to emptyMap<String, Long>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun createGroupConversation(
        title: String,
        description: String,
        memberUids: List<String>,
        creatorName: String
    ): Result<String> {
        val uid = requireUid()
        val cleanTitle = title.trim().take(100)
        if (cleanTitle.length < 2) return Result.failure(IllegalArgumentException("Group name must be at least 2 characters."))
        val finalMembers = (memberUids + uid).distinct().take(50)
        val ref = db.collection("conversations").document()
        return try {
            ref.set(
                mapOf(
                    "title" to cleanTitle,
                    "type" to "GROUP",
                    "groupDescription" to description.trim().take(300),
                    "memberUids" to finalMembers,
                    "adminUids" to listOf(uid),
                    "typingUids" to emptyList<String>(),
                    "lastMessage" to "$creatorName created the group",
                    "lastSenderId" to uid,
                    "lastReadBy" to emptyMap<String, Long>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            finalMembers.filter { it != uid }.forEach { other ->
                sendSocialNotification(
                    recipientUid = other,
                    title = "Group Invitation",
                    body = "$creatorName added you to $cleanTitle.",
                    category = "EVENT"
                )
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateGroupMembers(
        conversation: Conversation,
        updatedMembers: List<String>,
        newTitle: String? = null
    ): Result<Unit> = try {
        requireUid()
        val map = mutableMapOf<String, Any>(
            "memberUids" to updatedMembers.distinct().take(50),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!newTitle.isNullOrBlank()) map["title"] = newTitle.trim().take(100)
        db.collection("conversations").document(conversation.id).update(map).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "conversations/${conversation.id}")
        Result.failure(e)
    }

    suspend fun leaveGroup(conversation: Conversation): Result<Unit> = try {
        val uid = requireUid()
        val remaining = conversation.memberUids.filter { it != uid }
        db.collection("conversations").document(conversation.id).update(
            mapOf(
                "memberUids" to remaining,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "conversations/${conversation.id}")
        Result.failure(e)
    }

    suspend fun sendEnhancedMessage(
        conversation: Conversation,
        body: String,
        messageType: String = "TEXT",
        mediaDurationMs: Long = 0L,
        mediaAssetId: String = "",
        replyTo: ChatMessage? = null,
        senderName: String = "Explorer"
    ): Result<String> {
        val cleanBody = body.trim().take(2000)
        if (cleanBody.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
        val uid = requireUid()
        val convRef = db.collection("conversations").document(conversation.id)
        val msgRef = convRef.collection("messages").document()
        return try {
            val payload = mutableMapOf<String, Any>(
                "conversationId" to conversation.id,
                "senderId" to uid,
                "memberUids" to conversation.memberUids,
                "body" to cleanBody,
                "messageType" to messageType,
                "mediaDurationMs" to mediaDurationMs.coerceIn(0L, 600_000L),
                "readByUids" to listOf(uid),
                "deletedForUids" to emptyList<String>(),
                "deletedForAll" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (mediaAssetId.isNotBlank()) {
                payload["mediaAssetId"] = mediaAssetId.trim().take(128)
            }
            if (replyTo != null) {
                payload["replyToMessageId"] = replyTo.id
                payload["replyPreview"] = replyTo.body.take(120)
            }
            val batch = db.batch()
            batch.set(msgRef, payload)
            batch.update(
                convRef,
                mapOf(
                    "lastMessage" to cleanBody.take(500),
                    "lastSenderId" to uid,
                    "typingUids" to FieldValue.arrayRemove(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            conversation.memberUids.filter { it != uid }.take(10).forEach { recipient ->
                sendSocialNotification(
                    recipientUid = recipient,
                    title = "New Message • ${conversation.title.ifBlank { senderName }}",
                    body = cleanBody.take(120),
                    category = "MESSAGE"
                )
            }
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun setTyping(conversationId: String, typing: Boolean): Result<Unit> = try {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val op = if (typing) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid)
        db.collection("conversations").document(conversationId).update(
            mapOf("typingUids" to op, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (_: Exception) {
        Result.success(Unit)
    }

    suspend fun markConversationMessagesRead(conversationId: String, messages: List<ChatMessage>): Result<Unit> = try {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val unread = messages.filter { it.senderId != uid && uid !in it.readByUids }.take(20)
        if (unread.isEmpty()) return Result.success(Unit)
        val batch = db.batch()
        val convRef = db.collection("conversations").document(conversationId)
        unread.forEach { msg ->
            batch.update(
                convRef.collection("messages").document(msg.id),
                "readByUids", FieldValue.arrayUnion(uid)
            )
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (_: Exception) {
        Result.success(Unit)
    }

    suspend fun toggleMessageReaction(conversationId: String, message: ChatMessage, emoji: String): Result<Unit> = try {
        val uid = requireUid()
        val currentMap = message.reactions.mapValues { it.value.toMutableList() }.toMutableMap()
        val list = currentMap.getOrPut(emoji) { mutableListOf() }
        if (uid in list) list.remove(uid) else list.add(uid)
        if (list.isEmpty()) currentMap.remove(emoji)
        db.collection("conversations").document(conversationId)
            .collection("messages").document(message.id)
            .update("reactions", currentMap)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "messages/${message.id}")
        Result.failure(e)
    }

    suspend fun deleteMessageForSelf(conversationId: String, messageId: String): Result<Unit> = try {
        val uid = requireUid()
        db.collection("conversations").document(conversationId)
            .collection("messages").document(messageId)
            .update("deletedForUids", FieldValue.arrayUnion(uid))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "messages/$messageId")
        Result.failure(e)
    }

    suspend fun deleteMessageForEveryone(conversationId: String, messageId: String): Result<Unit> = try {
        requireUid()
        db.collection("conversations").document(conversationId)
            .collection("messages").document(messageId)
            .update(
                mapOf(
                    "body" to "Message deleted",
                    "deletedForAll" to true
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "messages/$messageId")
        Result.failure(e)
    }

    // --- SOCIAL FEED: POSTS, LIKES, COMMENTS, SAVED POSTS ---
    fun observePublicPosts(uid: String): Flow<List<SocialPost>> =
        db.collection("posts")
            .whereEqualTo("status", "ACTIVE")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(SocialPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .guardStream(uid, "posts")

    fun observeMyPosts(uid: String): Flow<List<SocialPost>> =
        db.collection("posts")
            .whereEqualTo("authorId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(SocialPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .guardStream(uid, "posts")

    fun observeMyLikes(uid: String): Flow<List<PostLike>> =
        db.collection("post_likes")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { it.toObjects(PostLike::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardStream(uid, "post_likes")

    fun observeMySavedPosts(uid: String): Flow<List<SavedPost>> =
        db.collection("saved_posts")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { it.toObjects(SavedPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardStream(uid, "saved_posts")

    fun observePostComments(uid: String, postId: String): Flow<List<PostComment>> =
        db.collection("comments")
            .whereEqualTo("postId", postId)
            .snapshots()
            .map { snap ->
                snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .guardStream(uid, "comments")

    suspend fun createPost(
        authorName: String,
        authorHandle: String,
        authorArchetype: String,
        postType: String,
        content: String,
        referenceTitle: String = "",
        visibility: String = "PUBLIC",
        mediaAssetId: String = ""
    ): Result<String> {
        val uid = requireUid()
        val cleanContent = content.trim().take(2000)
        if (cleanContent.isEmpty()) return Result.failure(IllegalArgumentException("Post cannot be empty."))
        val safeType = if (postType in listOf("TEXT", "IMAGE", "AVATAR_ACTIVITY", "WORLD_SHARE", "MISSION_ACHIEVEMENT", "CREATOR_SHARE")) postType else "TEXT"
        val safeVis = if (visibility in listOf("PUBLIC", "FRIENDS_ONLY", "PRIVATE")) visibility else "PUBLIC"
        val docRef = db.collection("posts").document()
        return try {
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to authorName.trim().take(60).ifEmpty { "Explorer" },
                "authorHandle" to authorHandle.trim().take(32).ifEmpty { "explorer" },
                "authorArchetype" to authorArchetype.trim().take(40),
                "postType" to safeType,
                "content" to cleanContent,
                "visibility" to safeVis,
                "status" to "ACTIVE",
                "likeCount" to 0L,
                "commentCount" to 0L,
                "shareCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            referenceTitle.trim().take(120).takeIf { it.isNotEmpty() }?.let {
                payload["referenceTitle"] = it
            }
            if (mediaAssetId.isNotBlank()) {
                payload["mediaAssetId"] = mediaAssetId.trim().take(128)
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun editOwnPost(postId: String, newContent: String, newVisibility: String): Result<Unit> = try {
        requireUid()
        val clean = newContent.trim().take(2000)
        require(clean.isNotEmpty()) { "Post content cannot be empty." }
        val safeVis = if (newVisibility in listOf("PUBLIC", "FRIENDS_ONLY", "PRIVATE")) newVisibility else "PUBLIC"
        db.collection("posts").document(postId).update(
            mapOf(
                "content" to clean,
                "visibility" to safeVis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
        Result.failure(e)
    }

    suspend fun deleteOwnPost(postId: String): Result<Unit> = try {
        requireUid()
        db.collection("posts").document(postId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "posts/$postId")
        Result.failure(e)
    }

    suspend fun toggleLike(post: SocialPost, likerName: String): Result<Boolean> {
        val uid = requireUid()
        val likeId = "${post.id}_${uid}"
        val likeRef = db.collection("post_likes").document(likeId)
        val postRef = db.collection("posts").document(post.id)
        return try {
            val nowLiked = db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                val currentCount = postSnap.getLong("likeCount") ?: 0L
                val likeSnap = tx.get(likeRef)
                if (likeSnap.exists()) {
                    tx.delete(likeRef)
                    tx.update(postRef, mapOf("likeCount" to (currentCount - 1L).coerceAtLeast(0L), "updatedAt" to FieldValue.serverTimestamp()))
                    false
                } else {
                    tx.set(likeRef, mapOf("postId" to post.id, "userId" to uid, "createdAt" to FieldValue.serverTimestamp()))
                    tx.update(postRef, mapOf("likeCount" to currentCount + 1L, "updatedAt" to FieldValue.serverTimestamp()))
                    true
                }
            }.await()
            if (nowLiked && post.authorId != uid) {
                sendSocialNotification(
                    recipientUid = post.authorId,
                    title = "Post Liked",
                    body = "${likerName.ifBlank { "An explorer" }} liked your post.",
                    category = "SOCIAL"
                )
            }
            Result.success(nowLiked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "post_likes/$likeId")
            Result.failure(e)
        }
    }

    suspend fun addComment(
        post: SocialPost,
        authorName: String,
        authorHandle: String,
        body: String,
        parentCommentId: String = ""
    ): Result<String> {
        val uid = requireUid()
        val clean = body.trim().take(1000)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Comment cannot be empty."))
        val postRef = db.collection("posts").document(post.id)
        val commentRef = db.collection("comments").document()
        return try {
            db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                val count = postSnap.getLong("commentCount") ?: 0L
                val payload = mutableMapOf<String, Any>(
                    "postId" to post.id,
                    "authorId" to uid,
                    "authorName" to authorName.trim().take(60).ifEmpty { "Explorer" },
                    "authorHandle" to authorHandle.trim().take(32).ifEmpty { "explorer" },
                    "body" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                if (parentCommentId.isNotBlank()) payload["parentCommentId"] = parentCommentId
                tx.set(commentRef, payload)
                tx.update(postRef, mapOf("commentCount" to count + 1L, "updatedAt" to FieldValue.serverTimestamp()))
            }.await()
            if (post.authorId != uid) {
                sendSocialNotification(
                    recipientUid = post.authorId,
                    title = "New Comment",
                    body = "$authorName: ${clean.take(100)}",
                    category = "SOCIAL"
                )
            }
            Result.success(commentRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, commentRef.path)
            Result.failure(e)
        }
    }

    suspend fun incrementShare(postId: String): Result<Unit> = try {
        requireUid()
        db.runTransaction { tx ->
            val ref = db.collection("posts").document(postId)
            val snap = tx.get(ref)
            val count = snap.getLong("shareCount") ?: 0L
            tx.update(ref, mapOf("shareCount" to count + 1L, "updatedAt" to FieldValue.serverTimestamp()))
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
        Result.failure(e)
    }

    suspend fun toggleSavePost(postId: String): Result<Boolean> {
        val uid = requireUid()
        val saveId = "${uid}_${postId}"
        val ref = db.collection("saved_posts").document(saveId)
        return try {
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.delete().await()
                Result.success(false)
            } else {
                ref.set(mapOf("userId" to uid, "postId" to postId, "createdAt" to FieldValue.serverTimestamp())).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "saved_posts/$saveId")
            Result.failure(e)
        }
    }

    suspend fun submitAppeal(reason: String): Result<String> {
        val uid = requireUid()
        val clean = reason.trim().take(1000)
        if (clean.length < 4) return Result.failure(IllegalArgumentException("Provide at least 4 characters explaining your appeal."))
        val ref = db.collection("appeals").document()
        return try {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "reason" to clean,
                    "status" to "OPEN",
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

    private suspend fun sendSocialNotification(
        recipientUid: String,
        title: String,
        body: String,
        category: String
    ) {
        try {
            val safeCat = if (category in listOf("SOCIAL", "MESSAGE", "EVENT")) category else "SOCIAL"
            db.collection("notifications").document().set(
                mapOf(
                    "userId" to recipientUid,
                    "title" to title.take(100),
                    "body" to body.take(400),
                    "category" to safeCat,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Social notification delivery failure should not roll back the primary action
        }
    }
}
