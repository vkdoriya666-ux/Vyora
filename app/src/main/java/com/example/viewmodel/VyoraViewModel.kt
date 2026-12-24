package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AuthValidation
import com.example.core.FirebaseAuthService
import com.example.core.PendingSignupMetadata
import com.example.core.UiState
import com.example.core.userFacingFirestoreMessage
import com.example.data.model.AiBlueprintResult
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
import com.example.data.model.MysteryCase
import com.example.data.model.NotificationItem
import com.example.data.model.UserAccount
import com.example.data.model.UserProfile
import com.example.data.model.VirtualWorld
import com.example.data.repository.VyoraAiRepository
import com.example.data.repository.VyoraRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "VyoraViewModel"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface AiGenState {
    data object Idle : AiGenState
    data class Streaming(val rawPreview: String) : AiGenState
    data class Ready(val result: AiBlueprintResult) : AiGenState
    data class Error(val message: String) : AiGenState
}

sealed interface CompanionChatState {
    data object Idle : CompanionChatState
    data class Streaming(val text: String) : CompanionChatState
    data class Reply(val text: String) : CompanionChatState
    data class Error(val message: String) : CompanionChatState
}

sealed interface UsernameCheckState {
    data object Idle : UsernameCheckState
    data object Checking : UsernameCheckState
    data class Available(val username: String) : UsernameCheckState
    data class Taken(val username: String) : UsernameCheckState
    data class Invalid(val message: String) : UsernameCheckState
}

class VyoraViewModel(
    private val repository: VyoraRepository,
    private val aiRepository: VyoraAiRepository,
    val currentUserId: String,
    user: FirebaseUser?,
    private val signupMeta: PendingSignupMetadata? = null
) : ViewModel() {

    private val authUser: FirebaseUser? = user
    private var usernameCheckJob: Job? = null

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, fallbackError, root)
                emit(UiState.Error(root.userFacingFirestoreMessage(fallbackError)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val userAccount: StateFlow<UiState<UserAccount?>> =
        repository.observeUserAccount(currentUserId).toUiState("Unable to load account.")

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("Unable to load profile.")

    val publicWorlds: StateFlow<UiState<List<VirtualWorld>>> =
        repository.observePublicWorlds(currentUserId).toUiState("Unable to load worlds.")

    val myWorlds: StateFlow<UiState<List<VirtualWorld>>> =
        repository.observeMyWorlds(currentUserId).toUiState("Unable to load your worlds.")

    val publicCharacters: StateFlow<UiState<List<AiCharacter>>> =
        repository.observePublicCharacters(currentUserId).toUiState("Unable to load AI companions.")

    val myAiCreations: StateFlow<UiState<List<AiCreation>>> =
        repository.observeMyAiCreations(currentUserId).toUiState("Unable to load AI creations.")

    val missions: StateFlow<UiState<List<Mission>>> =
        repository.observeActiveMissions(currentUserId).toUiState("Unable to load missions.")

    val mysteryCases: StateFlow<UiState<List<MysteryCase>>> =
        repository.observeActiveMysteryCases(currentUserId).toUiState("Unable to load mystery cases.")

    val marketplace: StateFlow<UiState<List<MarketplaceListing>>> =
        repository.observeMarketplace(currentUserId).toUiState("Unable to load marketplace.")

    val liveEvents: StateFlow<UiState<List<LiveEvent>>> =
        repository.observeLiveEvents(currentUserId).toUiState("Unable to load live events.")

    val notifications: StateFlow<UiState<List<NotificationItem>>> =
        repository.observeMyNotifications(currentUserId).toUiState("Unable to load notifications.")

    val avatars: StateFlow<UiState<List<AvatarConfig>>> =
        repository.observeMyAvatars(currentUserId).toUiState("Unable to load avatars.")

    val creatorItems: StateFlow<UiState<List<CreatorItem>>> =
        repository.observeMyCreatorItems(currentUserId).toUiState("Unable to load creator studio items.")

    val publicProfiles: StateFlow<UiState<List<UserProfile>>> =
        repository.observePublicProfiles(currentUserId).toUiState("Unable to load explorers.")

    val friendships: StateFlow<UiState<List<Friendship>>> =
        repository.observeMyFriendships(currentUserId).toUiState("Unable to load friends.")

    val conversations: StateFlow<UiState<List<Conversation>>> =
        repository.observeMyConversations(currentUserId).toUiState("Unable to load conversations.")

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        repository.observeConversationMessages(currentUserId, conversationId)

    private val _aiState = MutableStateFlow<AiGenState>(AiGenState.Idle)
    val aiState: StateFlow<AiGenState> = _aiState.asStateFlow()

    private val _companionState = MutableStateFlow<CompanionChatState>(CompanionChatState.Idle)
    val companionState: StateFlow<CompanionChatState> = _companionState.asStateFlow()

    private val _usernameStatus = MutableStateFlow<UsernameCheckState>(UsernameCheckState.Idle)
    val usernameStatus: StateFlow<UsernameCheckState> = _usernameStatus.asStateFlow()

    private val _emailVerified = MutableStateFlow(user?.isEmailVerified == true)
    val emailVerified: StateFlow<Boolean> = _emailVerified.asStateFlow()

    private val _verificationBusy = MutableStateFlow(false)
    val verificationBusy: StateFlow<Boolean> = _verificationBusy.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _actionBusy = MutableStateFlow(false)
    val actionBusy: StateFlow<Boolean> = _actionBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserAccountInitialized(
                uid = currentUserId,
                email = user?.email,
                displayName = user?.displayName,
                photoUrl = user?.photoUrl?.toString(),
                signupMeta = signupMeta
            )
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun resetAiState() {
        _aiState.value = AiGenState.Idle
    }

    fun checkUsernameAvailability(rawUsername: String) {
        usernameCheckJob?.cancel()
        val normalized = AuthValidation.normalizeUsername(rawUsername)
        if (normalized.isEmpty()) {
            _usernameStatus.value = UsernameCheckState.Idle
            return
        }
        val validation = AuthValidation.validateUsername(normalized)
        if (!validation.isValid) {
            _usernameStatus.value = UsernameCheckState.Invalid(validation.error ?: "Invalid username.")
            return
        }
        _usernameStatus.value = UsernameCheckState.Checking
        usernameCheckJob = viewModelScope.launch {
            delay(300L)
            val result = repository.checkUsernameAvailability(normalized, currentUserId)
            result.onSuccess { available ->
                _usernameStatus.value = if (available) {
                    UsernameCheckState.Available(normalized)
                } else {
                    UsernameCheckState.Taken(normalized)
                }
            }.onFailure { err ->
                _usernameStatus.value = UsernameCheckState.Invalid(
                    err.userFacingFirestoreMessage("Could not verify username availability.")
                )
            }
        }
    }

    fun saveProfileWizard(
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
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            val result = repository.saveProfileWizard(
                uid = currentUserId,
                handle = handle,
                displayName = displayName,
                archetype = archetype,
                bio = bio,
                photoUrl = photoUrl,
                avatarId = avatarId,
                profileTheme = profileTheme,
                interests = interests,
                profileVisibility = profileVisibility,
                friendRequestPreference = friendRequestPreference,
                discoveryEnabled = discoveryEnabled,
                ageVerified = signupMeta?.ageVerified,
                ageGroup = signupMeta?.ageGroup,
                termsAccepted = signupMeta?.termsAccepted
            )
            _actionBusy.value = false
            result.onSuccess {
                _toastMessage.value = "Identity synced with VYORA."
                onSuccess()
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not save profile.")
            }
        }
    }

    fun completeProfileSetup(
        handle: String,
        displayName: String,
        archetype: String,
        bio: String,
        onSuccess: () -> Unit = {}
    ) {
        saveProfileWizard(
            handle = handle,
            displayName = displayName,
            archetype = archetype,
            bio = bio,
            onSuccess = onSuccess
        )
    }

    fun updateProfilePhoto(photoUrl: String) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.updateProfilePhoto(currentUserId, photoUrl)
            _actionBusy.value = false
            _toastMessage.value = res.fold(
                onSuccess = { "Profile photo synced!" },
                onFailure = { it.userFacingFirestoreMessage("Could not update profile photo.") }
            )
        }
    }

    fun sendVerificationEmail() {
        viewModelScope.launch {
            _verificationBusy.value = true
            val res = FirebaseAuthService.sendEmailVerification()
            _verificationBusy.value = false
            res.onSuccess { msg ->
                _toastMessage.value = msg
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to send verification email."
            }
        }
    }

    fun refreshEmailVerification() {
        viewModelScope.launch {
            _verificationBusy.value = true
            val res = FirebaseAuthService.reloadAndCheckEmailVerified()
            res.onSuccess { verified ->
                _emailVerified.value = verified
                repository.syncVerificationFlags(currentUserId, verified)
                _toastMessage.value = if (verified) {
                    "Email verified. Creator Studio unlocked."
                } else {
                    "Email is still unverified. Click the link in your inbox and retry."
                }
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Unable to refresh verification status."
            }
            _verificationBusy.value = false
        }
    }

    fun deleteMyAccount(currentHandle: String?, onDeleted: () -> Unit) {
        viewModelScope.launch {
            _actionBusy.value = true
            val dataRes = repository.deleteMyAccountData(currentUserId, currentHandle)
            if (dataRes.isFailure) {
                _actionBusy.value = false
                _toastMessage.value = dataRes.exceptionOrNull()?.userFacingFirestoreMessage("Could not remove profile data.")
                return@launch
            }
            val authRes = FirebaseAuthService.deleteCurrentAuthUser()
            _actionBusy.value = false
            authRes.onSuccess {
                _toastMessage.value = "Account permanently deleted."
                onDeleted()
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage
                    ?: "Profile data deleted, but sign-in removal requires a fresh login."
            }
        }
    }

    fun generateWithAi(creationType: String, prompt: String) {
        if (prompt.trim().length < 4) {
            _aiState.value = AiGenState.Error("Enter at least 4 characters to guide VYORA Architect.")
            return
        }
        viewModelScope.launch {
            _aiState.value = AiGenState.Streaming("")
            val result = aiRepository.generateBlueprint(
                creationType = creationType,
                userPrompt = prompt.trim(),
                onStreamChunk = { chunk ->
                    _aiState.value = AiGenState.Streaming(chunk)
                }
            )
            result.onSuccess { blueprint ->
                _aiState.value = AiGenState.Ready(blueprint)
            }.onFailure { err ->
                _aiState.value = AiGenState.Error(
                    err.localizedMessage ?: "Generation failed. Please check your connection and try again."
                )
            }
        }
    }

    fun saveAiBlueprint(
        creationType: String,
        prompt: String,
        blueprint: AiBlueprintResult,
        publishAsWorld: Boolean = false
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            val saveRes = repository.saveAiCreation(
                creationType = creationType,
                prompt = prompt,
                title = blueprint.title,
                summary = blueprint.summary,
                details = blueprint.details,
                modelName = blueprint.modelName
            )
            if (saveRes.isSuccess && publishAsWorld && creationType == "WORLD") {
                repository.saveWorld(
                    title = blueprint.title,
                    theme = blueprint.theme,
                    description = blueprint.summary,
                    atmosphere = blueprint.details.lineSequence().firstOrNull().orEmpty().take(120),
                    visibility = "PUBLIC"
                )
            }
            if (saveRes.isSuccess && creationType == "CHARACTER") {
                repository.saveAiCharacter(
                    name = blueprint.title.take(60),
                    archetype = blueprint.theme.take(60),
                    personality = blueprint.summary.take(400),
                    greeting = "Welcome to VYORA. I am ${blueprint.title}."
                )
            }
            _actionBusy.value = false
            saveRes.onSuccess {
                _toastMessage.value = if (publishAsWorld && creationType == "WORLD") {
                    "World published to VYORA Universe."
                } else {
                    "Saved to your AI Creations."
                }
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not save AI creation.")
            }
        }
    }

    fun chatWithCompanion(companion: AiCharacter, message: String) {
        if (message.isBlank()) return
        viewModelScope.launch {
            _companionState.value = CompanionChatState.Streaming("")
            val res = aiRepository.chatWithCompanion(
                companionName = companion.name,
                personality = companion.personality,
                message = message.trim(),
                onStreamChunk = { partial ->
                    _companionState.value = CompanionChatState.Streaming(partial)
                }
            )
            res.onSuccess { reply ->
                _companionState.value = CompanionChatState.Reply(reply)
            }.onFailure { err ->
                _companionState.value = CompanionChatState.Error(
                    err.localizedMessage ?: "Companion unavailable."
                )
            }
        }
    }

    fun resetCompanionChat() {
        _companionState.value = CompanionChatState.Idle
    }

    fun createMission(
        title: String,
        description: String,
        category: String,
        difficulty: String,
        rewardXp: Long,
        rewardCredits: Long,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.createMission(title, description, category, difficulty, rewardXp, rewardCredits)
            _actionBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Mission deployed to Universe."
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Failed to create mission.")
            }
        }
    }

    fun completeMission(missionId: String) {
        viewModelScope.launch {
            val res = repository.completeMission(missionId)
            res.onSuccess {
                _toastMessage.value = "Mission marked complete."
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not update mission.")
            }
        }
    }

    fun sendFriendRequest(recipientId: String) {
        viewModelScope.launch {
            val res = repository.sendFriendRequest(recipientId)
            res.onSuccess {
                _toastMessage.value = "Friend request sent."
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not send friend request.")
            }
        }
    }

    fun acceptFriend(friendshipId: String) {
        viewModelScope.launch {
            val res = repository.updateFriendshipStatus(friendshipId, "ACCEPTED")
            res.onSuccess {
                _toastMessage.value = "Friend added."
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not accept request.")
            }
        }
    }

    fun createConversation(title: String, otherUid: String, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.createConversation(title, otherUid)
            res.onSuccess { id ->
                _toastMessage.value = "Conversation ready."
                onCreated(id)
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not open conversation.")
            }
        }
    }

    fun sendMessage(conversationId: String, memberUids: List<String>, body: String) {
        viewModelScope.launch {
            val res = repository.sendMessage(conversationId, memberUids, body)
            res.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Message failed to send.")
            }
        }
    }

    fun submitCreatorItem(
        title: String,
        category: String,
        description: String,
        priceCredits: Long,
        onDone: () -> Unit = {}
    ) {
        if (!authUser?.email.isNullOrBlank() && !_emailVerified.value) {
            _toastMessage.value = "Verify your email in Settings → Email Verification before submitting creator items."
            return
        }
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.submitCreatorItem(title, category, description, priceCredits)
            _actionBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Item submitted for moderation review."
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not submit item.")
            }
        }
    }

    fun saveAvatar(name: String, style: String, accentHex: String) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.saveAvatar(name, style, accentHex)
            _actionBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Avatar loadout saved."
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not save avatar.")
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            val res = repository.deleteNotification(id)
            res.onFailure {
                _toastMessage.value = it.userFacingFirestoreMessage("Failed to delete notification.")
            }
        }
    }

    fun submitReport(targetType: String, targetId: String, reason: String) {
        viewModelScope.launch {
            val res = repository.submitReport(targetType, targetId, reason, "Submitted from VYORA app.")
            res.onSuccess {
                _toastMessage.value = "Safety report queued for moderators."
            }.onFailure {
                _toastMessage.value = it.userFacingFirestoreMessage("Failed to submit report.")
            }
        }
    }
}
