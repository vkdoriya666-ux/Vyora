package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.userFacingFirestoreMessage
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.Friendship
import com.example.data.model.PostComment
import com.example.data.model.PostLike
import com.example.data.model.SavedPost
import com.example.data.model.SocialPost
import com.example.data.model.UserBlock
import com.example.data.model.UserPresence
import com.example.data.repository.SocialRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val SOCIAL_TAG = "SocialViewModel"
private const val SOCIAL_STOP_TIMEOUT_MS = 5000L

class SocialViewModel(
    private val socialRepository: SocialRepository,
    val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<T>.toSocialState(fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(SOCIAL_TAG, fallbackError, root)
                emit(UiState.Error(root.userFacingFirestoreMessage(fallbackError)))
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(SOCIAL_STOP_TIMEOUT_MS),
                UiState.Loading
            )

    val visiblePresence: StateFlow<UiState<List<UserPresence>>> =
        socialRepository.observeVisiblePresence(currentUserId)
            .toSocialState("Unable to load presence.")

    val myBlocks: StateFlow<UiState<List<UserBlock>>> =
        socialRepository.observeMyBlocks(currentUserId)
            .toSocialState("Unable to load blocked users.")

    val publicPosts: StateFlow<UiState<List<SocialPost>>> =
        socialRepository.observePublicPosts(currentUserId)
            .toSocialState("Unable to load social feed.")

    val myPosts: StateFlow<UiState<List<SocialPost>>> =
        socialRepository.observeMyPosts(currentUserId)
            .toSocialState("Unable to load your posts.")

    val myLikes: StateFlow<UiState<List<PostLike>>> =
        socialRepository.observeMyLikes(currentUserId)
            .toSocialState("Unable to load liked posts.")

    val mySavedPosts: StateFlow<UiState<List<SavedPost>>> =
        socialRepository.observeMySavedPosts(currentUserId)
            .toSocialState("Unable to load saved posts.")

    fun observeComments(postId: String): Flow<List<PostComment>> =
        socialRepository.observePostComments(currentUserId, postId)

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _actionBusy = MutableStateFlow(false)
    val actionBusy: StateFlow<Boolean> = _actionBusy.asStateFlow()

    private val _sharePresenceEnabled = MutableStateFlow(true)
    val sharePresenceEnabled: StateFlow<Boolean> = _sharePresenceEnabled.asStateFlow()

    fun clearToast() {
        _toastMessage.value = null
    }

    // --- Presence ---
    fun setOnline(online: Boolean, showPresence: Boolean = _sharePresenceEnabled.value) {
        viewModelScope.launch {
            socialRepository.updatePresence(online = online, showPresence = showPresence)
        }
    }

    fun toggleSharePresence(enabled: Boolean) {
        _sharePresenceEnabled.value = enabled
        viewModelScope.launch {
            val res = socialRepository.updatePresence(online = enabled, showPresence = enabled)
            res.onSuccess {
                _toastMessage.value = if (enabled) "Online presence visible." else "Online presence hidden."
            }
        }
    }

    // --- Blocks ---
    fun blockUser(blockedUid: String, label: String = "User") {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = socialRepository.blockUser(blockedUid)
            _actionBusy.value = false
            _toastMessage.value = res.fold(
                onSuccess = { "$label blocked." },
                onFailure = { it.userFacingFirestoreMessage("Could not block user.") }
            )
        }
    }

    fun unblockUser(blockedUid: String, label: String = "User") {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = socialRepository.unblockUser(blockedUid)
            _actionBusy.value = false
            _toastMessage.value = res.fold(
                onSuccess = { "$label unblocked." },
                onFailure = { it.userFacingFirestoreMessage("Could not unblock user.") }
            )
        }
    }

    // --- Friendships ---
    fun sendFriendRequest(recipientId: String, senderName: String) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = socialRepository.sendFriendRequest(recipientId, senderName)
            _actionBusy.value = false
            _toastMessage.value = res.fold(
                onSuccess = { "Friend request sent." },
                onFailure = { it.userFacingFirestoreMessage("Could not send friend request.") }
            )
        }
    }

    fun acceptFriendRequest(friendship: Friendship, acceptorName: String) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = socialRepository.acceptFriendRequest(friendship, acceptorName)
            _actionBusy.value = false
            _toastMessage.value = res.fold(
                onSuccess = { "Friend request accepted." },
                onFailure = { it.userFacingFirestoreMessage("Could not accept request.") }
            )
        }
    }

    fun removeOrCancelFriendship(friendshipId: String, message: String = "Connection removed.") {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = socialRepository.removeOrCancelFriendship(friendshipId)
            _actionBusy.value = false
            _toastMessage.value = res.fold(
                onSuccess = { message },
                onFailure = { it.userFacingFirestoreMessage("Could not update connection.") }
            )
        }
    }

    // --- Direct & Group Chat ---
    fun openOrCreateDirectChat(title: String, otherUid: String, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = socialRepository.createOrGetDirectConversation(title, otherUid)
            _actionBusy.value = false
            res.onSuccess { id ->
                onOpened(id)
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not open conversation.")
            }
        }
    }

    fun createGroupChat(
        title: String,
        description: String,
        memberUids: List<String>,
        creatorName: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = socialRepository.createGroupConversation(title, description, memberUids, creatorName)
            _actionBusy.value = false
            res.onSuccess { id ->
                _toastMessage.value = "Group created."
                onCreated(id)
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not create group.")
            }
        }
    }

    fun updateGroupMembers(conversation: Conversation, updatedMembers: List<String>, newTitle: String? = null) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = socialRepository.updateGroupMembers(conversation, updatedMembers, newTitle)
            _actionBusy.value = false
            _toastMessage.value = res.fold(
                onSuccess = { "Group updated." },
                onFailure = { it.userFacingFirestoreMessage("Could not update group.") }
            )
        }
    }

    fun leaveGroup(conversation: Conversation, onLeft: () -> Unit) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = socialRepository.leaveGroup(conversation)
            _actionBusy.value = false
            res.onSuccess {
                _toastMessage.value = "You left ${conversation.title}."
                onLeft()
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not leave group.")
            }
        }
    }

    fun sendEnhancedMessage(
        conversation: Conversation,
        body: String,
        messageType: String = "TEXT",
        mediaDurationMs: Long = 0L,
        mediaAssetId: String = "",
        replyTo: ChatMessage? = null,
        senderName: String = "Explorer"
    ) {
        viewModelScope.launch {
            val res = socialRepository.sendEnhancedMessage(
                conversation = conversation,
                body = body,
                messageType = messageType,
                mediaDurationMs = mediaDurationMs,
                mediaAssetId = mediaAssetId,
                replyTo = replyTo,
                senderName = senderName
            )
            res.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Message failed to send.")
            }
        }
    }

    fun setTyping(conversationId: String, typing: Boolean) {
        viewModelScope.launch {
            socialRepository.setTyping(conversationId, typing)
        }
    }

    fun markMessagesRead(conversationId: String, messages: List<ChatMessage>) {
        viewModelScope.launch {
            socialRepository.markConversationMessagesRead(conversationId, messages)
        }
    }

    fun toggleReaction(conversationId: String, message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            val res = socialRepository.toggleMessageReaction(conversationId, message, emoji)
            res.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not update reaction.")
            }
        }
    }

    fun deleteMessageForSelf(conversationId: String, messageId: String) {
        viewModelScope.launch {
            val res = socialRepository.deleteMessageForSelf(conversationId, messageId)
            _toastMessage.value = res.fold(
                onSuccess = { "Message removed for you." },
                onFailure = { it.userFacingFirestoreMessage("Could not remove message.") }
            )
        }
    }

    fun deleteMessageForEveryone(conversationId: String, messageId: String) {
        viewModelScope.launch {
            val res = socialRepository.deleteMessageForEveryone(conversationId, messageId)
            _toastMessage.value = res.fold(
                onSuccess = { "Message deleted for everyone." },
                onFailure = { it.userFacingFirestoreMessage("Only sender can delete for everyone.") }
            )
        }
    }

    // --- Social Feed ---
    fun createPost(
        authorName: String,
        authorHandle: String,
        authorArchetype: String,
        postType: String,
        content: String,
        referenceTitle: String = "",
        visibility: String = "PUBLIC",
        mediaAssetId: String = "",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = socialRepository.createPost(
                authorName = authorName,
                authorHandle = authorHandle,
                authorArchetype = authorArchetype,
                postType = postType,
                content = content,
                referenceTitle = referenceTitle,
                visibility = visibility,
                mediaAssetId = mediaAssetId
            )
            _actionBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Post published."
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not publish post.")
            }
        }
    }

    fun editOwnPost(postId: String, newContent: String, newVisibility: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = socialRepository.editOwnPost(postId, newContent, newVisibility)
            _actionBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Post updated."
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not update post.")
            }
        }
    }

    fun deleteOwnPost(postId: String) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = socialRepository.deleteOwnPost(postId)
            _actionBusy.value = false
            _toastMessage.value = res.fold(
                onSuccess = { "Post deleted." },
                onFailure = { it.userFacingFirestoreMessage("Could not delete post.") }
            )
        }
    }

    fun toggleLike(post: SocialPost, likerName: String) {
        viewModelScope.launch {
            val res = socialRepository.toggleLike(post, likerName)
            res.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not update like.")
            }
        }
    }

    fun addComment(
        post: SocialPost,
        authorName: String,
        authorHandle: String,
        body: String,
        parentCommentId: String = "",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = socialRepository.addComment(post, authorName, authorHandle, body, parentCommentId)
            _actionBusy.value = false
            res.onSuccess {
                _toastMessage.value = if (parentCommentId.isBlank()) "Comment posted." else "Reply posted."
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not post comment.")
            }
        }
    }

    fun sharePost(postId: String) {
        viewModelScope.launch {
            val res = socialRepository.incrementShare(postId)
            _toastMessage.value = res.fold(
                onSuccess = { "Post share recorded." },
                onFailure = { it.userFacingFirestoreMessage("Could not record share.") }
            )
        }
    }

    fun toggleSavePost(postId: String) {
        viewModelScope.launch {
            val res = socialRepository.toggleSavePost(postId)
            res.onSuccess { saved ->
                _toastMessage.value = if (saved) "Saved to bookmarks." else "Removed from saved."
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not update saved state.")
            }
        }
    }

    // --- Appeals ---
    fun submitAppeal(reason: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = socialRepository.submitAppeal(reason)
            _actionBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Appeal submitted for moderation review."
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not submit appeal.")
            }
        }
    }
}
