package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.userFacingFirestoreMessage
import com.example.data.model.CreatorWorld
import com.example.data.model.VirtualWorld
import com.example.data.model.WorldAccessRequest
import com.example.data.model.WorldCategory
import com.example.data.model.WorldFavorite
import com.example.data.model.WorldParticipant
import com.example.data.model.WorldVisit
import com.example.data.repository.UniverseRepository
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

private const val UNIVERSE_TAG = "UniverseViewModel"
private const val UNIVERSE_TIMEOUT_MS = 5000L

data class ActiveWorldSession(
    val worldId: String,
    val worldTitle: String,
    val category: String,
    val visitId: String?,
    val enteredAtMs: Long
)

class UniverseViewModel(
    private val repo: UniverseRepository,
    val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<T>.toUniverseState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(UNIVERSE_TAG, label, root)
                emit(UiState.Error(root.userFacingFirestoreMessage(label)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(UNIVERSE_TIMEOUT_MS), UiState.Loading)

    val categories: StateFlow<UiState<List<WorldCategory>>> =
        repo.observeWorldCategories(currentUserId).toUniverseState("Unable to load universe categories.")

    val publicCreatorWorlds: StateFlow<UiState<List<CreatorWorld>>> =
        repo.observePublicCreatorWorlds(currentUserId).toUniverseState("Unable to load creator worlds.")

    val myCreatorWorlds: StateFlow<UiState<List<CreatorWorld>>> =
        repo.observeMyCreatorWorlds(currentUserId).toUniverseState("Unable to load your creator worlds.")

    val myVisits: StateFlow<UiState<List<WorldVisit>>> =
        repo.observeMyVisits(currentUserId).toUniverseState("Unable to load visit history.")

    val myFavorites: StateFlow<UiState<List<WorldFavorite>>> =
        repo.observeMyFavorites(currentUserId).toUniverseState("Unable to load favorite worlds.")

    val myAccessRequests: StateFlow<UiState<List<WorldAccessRequest>>> =
        repo.observeMyAccessRequests(currentUserId).toUniverseState("Unable to load access requests.")

    val incomingAccessRequests: StateFlow<UiState<List<WorldAccessRequest>>> =
        repo.observeIncomingAccessRequests(currentUserId).toUniverseState("Unable to load incoming requests.")

    fun observeParticipants(worldId: String): Flow<List<WorldParticipant>> =
        repo.observeActiveParticipants(currentUserId, worldId)

    private val _activeSession = MutableStateFlow<ActiveWorldSession?>(null)
    val activeSession: StateFlow<ActiveWorldSession?> = _activeSession.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun clearToast() {
        _toastMessage.value = null
    }

    fun createWorld(
        title: String,
        theme: String,
        category: String,
        description: String,
        atmosphere: String,
        rules: String,
        visibility: String,
        ageRating: String = "ALL",
        onDone: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repo.createUniverseWorld(title, theme, category, description, atmosphere, rules, visibility, ageRating)
            _busy.value = false
            res.onSuccess { id ->
                _toastMessage.value = "World portal published to Universe."
                onDone(id)
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not publish world.")
            }
        }
    }

    fun updateWorldSettings(
        worldId: String,
        title: String,
        description: String,
        rules: String,
        visibility: String,
        category: String
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repo.updateWorldSettings(worldId, title, description, rules, visibility, category)
            _busy.value = false
            _toastMessage.value = res.fold(
                onSuccess = { "World permissions updated." },
                onFailure = { it.userFacingFirestoreMessage("Could not update world settings.") }
            )
        }
    }

    fun toggleFavorite(worldId: String, worldTitle: String, category: String, isVirtualWorldDoc: Boolean) {
        viewModelScope.launch {
            val res = repo.toggleFavoriteWorld(worldId, worldTitle, category, isVirtualWorldDoc)
            res.onSuccess { fav ->
                _toastMessage.value = if (fav) "Added to favorite worlds." else "Removed from favorites."
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not update favorite.")
            }
        }
    }

    fun enterWorld(
        worldId: String,
        worldTitle: String,
        category: String,
        displayName: String,
        isVirtualWorldDoc: Boolean,
        onEntered: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repo.enterWorld(worldId, worldTitle, category, displayName, isVirtualWorldDoc)
            _busy.value = false
            res.onSuccess { visitId ->
                _activeSession.value = ActiveWorldSession(
                    worldId = worldId,
                    worldTitle = worldTitle,
                    category = category,
                    visitId = visitId,
                    enteredAtMs = System.currentTimeMillis()
                )
                onEntered()
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not enter world.")
            }
        }
    }

    fun exitActiveWorld(onExited: () -> Unit = {}) {
        val session = _activeSession.value
        if (session == null) {
            onExited()
            return
        }
        val durationSec = ((System.currentTimeMillis() - session.enteredAtMs) / 1000L).coerceAtLeast(0L)
        viewModelScope.launch {
            repo.exitWorld(session.worldId, session.visitId, durationSec)
            _activeSession.value = null
            _toastMessage.value = "Exited ${session.worldTitle} (${durationSec}s recorded)."
            onExited()
        }
    }

    fun requestAccess(world: VirtualWorld, requesterName: String, message: String) {
        viewModelScope.launch {
            _busy.value = true
            val res = repo.requestWorldAccess(world, requesterName, message)
            _busy.value = false
            _toastMessage.value = res.fold(
                onSuccess = { "Entry request sent to world owner." },
                onFailure = { it.userFacingFirestoreMessage("Could not request access.") }
            )
        }
    }

    fun respondAccessRequest(requestId: String, status: String) {
        viewModelScope.launch {
            val res = repo.respondAccessRequest(requestId, status)
            _toastMessage.value = res.fold(
                onSuccess = { "Request marked $status." },
                onFailure = { it.userFacingFirestoreMessage("Could not update request.") }
            )
        }
    }

    fun submitCreatorWorld(
        title: String,
        category: String,
        description: String,
        rules: String,
        priceCredits: Long,
        visibility: String
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repo.submitCreatorWorld(title, category, description, rules, priceCredits, visibility)
            _busy.value = false
            _toastMessage.value = res.fold(
                onSuccess = { "Creator world submitted for review." },
                onFailure = { it.userFacingFirestoreMessage("Could not submit creator world.") }
            )
        }
    }

    fun inviteFriend(recipientUid: String, senderName: String, worldTitle: String) {
        viewModelScope.launch {
            val res = repo.sendWorldInviteNotification(recipientUid, senderName, worldTitle)
            _toastMessage.value = res.fold(
                onSuccess = { "Universe invite sent." },
                onFailure = { it.userFacingFirestoreMessage("Could not send invite.") }
            )
        }
    }
}
