package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.userFacingFirestoreMessage
import com.example.data.model.EventRoomMessage
import com.example.data.model.EventRsvp
import com.example.data.model.MarketplaceListing
import com.example.data.model.MediaAsset
import com.example.data.model.MiniGameScore
import com.example.data.model.MysteryProgress
import com.example.data.model.OrderRequest
import com.example.data.model.OwnedItem
import com.example.data.model.WorldPosition
import com.example.data.repository.ExpansionRepository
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

private const val EXP_TAG = "ExpansionViewModel"

class ExpansionViewModel(
    private val repo: ExpansionRepository,
    val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<T>.toExpState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(EXP_TAG, label, fsError ?: error)
                emit(UiState.Error((fsError ?: error).userFacingFirestoreMessage(label)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myMysteryProgress: StateFlow<UiState<List<MysteryProgress>>> =
        repo.observeMyMysteryProgress(currentUserId).toExpState("Unable to load case progress.")

    val myOrders: StateFlow<UiState<List<OrderRequest>>> =
        repo.observeMyOrders(currentUserId).toExpState("Unable to load orders.")

    val myOwnedItems: StateFlow<UiState<List<OwnedItem>>> =
        repo.observeMyOwnedItems(currentUserId).toExpState("Unable to load inventory.")

    fun observeLeaderboard(worldId: String?): Flow<List<MiniGameScore>> =
        repo.observeLeaderboard(worldId)

    fun observeEventRsvps(eventId: String): Flow<List<EventRsvp>> =
        repo.observeEventRsvps(eventId)

    fun observeEventMessages(eventId: String): Flow<List<EventRoomMessage>> =
        repo.observeEventMessages(eventId)

    suspend fun fetchMediaAsset(assetId: String): MediaAsset? =
        repo.fetchMediaAsset(assetId)

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun clearToast() {
        _toastMessage.value = null
    }

    fun uploadImage(context: Context, uri: Uri, scope: String, maxDim: Int = 1080, onUploaded: (String) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = repo.uploadImageAsset(context, uri, scope, maxDim)
            _busy.value = false
            res.onSuccess { assetId ->
                onUploaded(assetId)
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Image upload failed."
            }
        }
    }

    fun uploadVoiceNote(filePath: String, durationMs: Long, onUploaded: (String) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = repo.uploadVoiceAsset(filePath, durationMs)
            _busy.value = false
            res.onSuccess { assetId ->
                onUploaded(assetId)
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Voice note upload failed."
            }
        }
    }

    fun saveMysteryProgress(
        caseId: String,
        discoveredClues: List<Long>,
        selectedHypothesis: String,
        attempts: Long,
        status: String
    ) {
        viewModelScope.launch {
            val res = repo.saveMysteryProgress(caseId, discoveredClues, selectedHypothesis, attempts, status)
            res.onSuccess {
                if (status == "SOLVED") {
                    _toastMessage.value = "Case Solved! Progress saved."
                }
            }.onFailure { err ->
                _toastMessage.value = err.userFacingFirestoreMessage("Could not save case progress.")
            }
        }
    }

    fun submitMiniGameScore(displayName: String, worldId: String, score: Long, durationSeconds: Long) {
        viewModelScope.launch {
            val res = repo.submitMiniGameScore(displayName, worldId, "COSMIC_ORBS", score, durationSeconds)
            _toastMessage.value = res.fold(
                onSuccess = { "Score $score saved to leaderboard!" },
                onFailure = { it.userFacingFirestoreMessage("Could not save score.") }
            )
        }
    }

    fun setEventRsvp(eventId: String, displayName: String, status: String) {
        viewModelScope.launch {
            val res = repo.setEventRsvp(eventId, displayName, status)
            _toastMessage.value = res.fold(
                onSuccess = {
                    when (status) {
                        "CHECKED_IN" -> "Checked into Live Event Room."
                        "GOING" -> "RSVP confirmed."
                        else -> "Left event room."
                    }
                },
                onFailure = { it.userFacingFirestoreMessage("Could not update RSVP.") }
            )
        }
    }

    fun sendEventMessage(eventId: String, senderName: String, body: String) {
        viewModelScope.launch {
            val res = repo.sendEventMessage(eventId, senderName, body)
            if (res.isFailure) {
                _toastMessage.value = res.exceptionOrNull()?.userFacingFirestoreMessage("Message failed.")
            }
        }
    }

    fun claimFreeItem(item: MarketplaceListing) {
        viewModelScope.launch {
            _busy.value = true
            val res = repo.claimFreeMarketplaceItem(item)
            _busy.value = false
            _toastMessage.value = res.fold(
                onSuccess = { "'${item.title}' added to your inventory!" },
                onFailure = { it.userFacingFirestoreMessage("Could not claim item.") }
            )
        }
    }

    fun submitOrder(
        userDisplayName: String,
        kind: String,
        itemId: String,
        itemTitle: String,
        itemCategory: String,
        priceCredits: Long,
        amountCents: Long,
        paymentRef: String = ""
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repo.createOrderRequest(
                userDisplayName, kind, itemId, itemTitle, itemCategory, priceCredits, amountCents, "USD", paymentRef
            )
            _busy.value = false
            _toastMessage.value = res.fold(
                onSuccess = { "Order submitted for verification." },
                onFailure = { it.userFacingFirestoreMessage("Could not submit order.") }
            )
        }
    }

    fun toggleEquipped(owned: OwnedItem) {
        viewModelScope.launch {
            val res = repo.toggleOwnedItemEquipped(owned)
            _toastMessage.value = res.fold(
                onSuccess = { if (!owned.equipped) "Equipped ${owned.title}." else "Unequipped ${owned.title}." },
                onFailure = { it.userFacingFirestoreMessage("Could not update item.") }
            )
        }
    }

    fun observeWorldPositions(worldId: String): Flow<List<WorldPosition>> =
        repo.observeWorldPositions(worldId)

    fun updateWorldPosition(
        worldId: String,
        displayName: String,
        archetype: String,
        x: Float,
        y: Float,
        accentHex: String,
        emote: String
    ) {
        viewModelScope.launch {
            repo.upsertWorldPosition(worldId, displayName, archetype, x, y, accentHex, emote)
        }
    }

    fun leaveWorldPosition(worldId: String) {
        viewModelScope.launch {
            repo.clearWorldPosition(worldId)
        }
    }
}
