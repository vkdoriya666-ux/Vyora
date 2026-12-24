package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.userFacingFirestoreMessage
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
import com.example.data.repository.VyoraAdminRepository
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

private const val TAG = "AdminViewModel"

sealed interface AdminAccessState {
    data object Checking : AdminAccessState
    data object Denied : AdminAccessState
    data class Authorized(val role: AdminRole) : AdminAccessState
    data class Error(val message: String) : AdminAccessState
}

class AdminViewModel(
    private val adminRepo: VyoraAdminRepository
) : ViewModel() {

    private val _accessState = MutableStateFlow<AdminAccessState>(AdminAccessState.Checking)
    val accessState: StateFlow<AdminAccessState> = _accessState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private fun <T> Flow<List<T>>.toAdminState(label: String): StateFlow<UiState<List<T>>> =
        map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Admin stream error ($label)", root)
                emit(UiState.Error(root.userFacingFirestoreMessage("Access restricted for $label.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val users by lazy { adminRepo.observeAllUsers().toAdminState("users") }
    val reports by lazy { adminRepo.observeReports().toAdminState("reports") }
    val memberships by lazy { adminRepo.observeMemberships().toAdminState("memberships") }
    val transactions by lazy { adminRepo.observeTransactions().toAdminState("transactions") }
    val orderRequests by lazy { adminRepo.observeOrderRequests().toAdminState("order_requests") }
    val marketplace by lazy { adminRepo.observeMarketplaceAll().toAdminState("marketplace") }
    val creatorItems by lazy { adminRepo.observeCreatorItems().toAdminState("creator_items") }
    val liveEvents by lazy { adminRepo.observeLiveEvents().toAdminState("live_events") }
    val missions by lazy { adminRepo.observeMissions().toAdminState("missions") }
    val mysteryCases by lazy { adminRepo.observeMysteryCases().toAdminState("mystery_cases") }
    val adminUsers by lazy { adminRepo.observeAdminUsers().toAdminState("admin_users") }
    val auditLogs by lazy { adminRepo.observeAuditLogs().toAdminState("admin_audit_logs") }
    val appSettings by lazy { adminRepo.observeAppSettings().toAdminState("app_settings") }
    val featureFlags by lazy { adminRepo.observeFeatureFlags().toAdminState("feature_flags") }
    val posts by lazy { adminRepo.observeAllPosts().toAdminState("posts") }
    val appeals by lazy { adminRepo.observeAppeals().toAdminState("appeals") }
    val allWorlds by lazy { adminRepo.observeAllWorlds().toAdminState("virtual_worlds") }
    val allCreatorWorlds by lazy { adminRepo.observeAllCreatorWorlds().toAdminState("creator_worlds") }
    val worldCategories by lazy { adminRepo.observeWorldCategories().toAdminState("world_categories") }
    val allVisits by lazy { adminRepo.observeAllVisits().toAdminState("world_visits") }

    fun verifyAccess() {
        viewModelScope.launch {
            _accessState.value = AdminAccessState.Checking
            val res = adminRepo.verifyAdminRole()
            res.onSuccess { role ->
                _accessState.value = if (role != null) {
                    AdminAccessState.Authorized(role)
                } else {
                    AdminAccessState.Denied
                }
            }.onFailure { err ->
                _accessState.value = AdminAccessState.Error(
                    err.userFacingFirestoreMessage("Failed to verify admin permissions.")
                )
            }
        }
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    private fun currentRole(): AdminRole? = (_accessState.value as? AdminAccessState.Authorized)?.role

    fun resolveReport(reportId: String, status: String) {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val res = adminRepo.updateReportStatus(role, reportId, status)
            _statusMessage.value = res.fold(
                onSuccess = { "Report marked $status." },
                onFailure = { it.userFacingFirestoreMessage("Failed to update report.") }
            )
        }
    }

    fun updateUserStatus(targetUid: String, status: String) {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val res = adminRepo.updateUserStatus(role, targetUid, status)
            _statusMessage.value = res.fold(
                onSuccess = { "Account updated to $status." },
                onFailure = { it.userFacingFirestoreMessage("Failed to update account status.") }
            )
        }
    }

    fun approveCreatorItem(item: CreatorItem) {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val res = adminRepo.approveCreatorItemToMarketplace(role, item)
            _statusMessage.value = res.fold(
                onSuccess = { "Approved '${item.title}' to Marketplace." },
                onFailure = { it.userFacingFirestoreMessage("Failed to approve item.") }
            )
        }
    }

    fun createLiveEvent(title: String, description: String, category: String, status: String) {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val res = adminRepo.createLiveEvent(role, title, description, category, status)
            _statusMessage.value = res.fold(
                onSuccess = { "Live event published." },
                onFailure = { it.userFacingFirestoreMessage("Failed to create event.") }
            )
        }
    }

    fun createMysteryCase(title: String, synopsis: String, difficulty: String, rewardXp: Long, clues: Long) {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val res = adminRepo.createMysteryCase(role, title, synopsis, difficulty, rewardXp, clues)
            _statusMessage.value = res.fold(
                onSuccess = { "Mystery case created." },
                onFailure = { it.userFacingFirestoreMessage("Failed to create mystery.") }
            )
        }
    }

    fun toggleFeatureFlag(flag: FeatureFlag) {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val res = adminRepo.upsertFeatureFlag(
                role, flag.id, flag.label, flag.description, !flag.enabled
            )
            _statusMessage.value = res.fold(
                onSuccess = { "Flag '${flag.label}' set to ${!flag.enabled}." },
                onFailure = { it.userFacingFirestoreMessage("Super Admin access required.") }
            )
        }
    }

    fun sendNotification(recipientUid: String, title: String, body: String) {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val res = adminRepo.sendSystemNotification(role, recipientUid, title, body, "ANNOUNCEMENT")
            _statusMessage.value = res.fold(
                onSuccess = { "Notification queued." },
                onFailure = { it.userFacingFirestoreMessage("Failed to send notification.") }
            )
        }
    }

    fun hideOrRestorePost(postId: String, newStatus: String) {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val res = adminRepo.hideOrRestorePost(role, postId, newStatus)
            _statusMessage.value = res.fold(
                onSuccess = { if (newStatus == "HIDDEN") "Post hidden from public feed." else "Post restored." },
                onFailure = { it.userFacingFirestoreMessage("Moderator access required.") }
            )
        }
    }

    fun resolveAppeal(appealId: String, status: String, note: String = "") {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val res = adminRepo.resolveAppeal(role, appealId, status, note)
            _statusMessage.value = res.fold(
                onSuccess = { "Appeal marked $status." },
                onFailure = { it.userFacingFirestoreMessage("Could not resolve appeal.") }
            )
        }
    }

    fun upsertWorldCategory(
        key: String,
        name: String,
        zoneKey: String,
        description: String,
        accentHex: String = "#22D3EE",
        enabled: Boolean = true,
        sortOrder: Long = 0L
    ) {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val res = adminRepo.upsertWorldCategory(role, key, name, zoneKey, description, accentHex, enabled, sortOrder)
            _statusMessage.value = res.fold(
                onSuccess = { "Universe category '$name' saved." },
                onFailure = { it.userFacingFirestoreMessage("Moderator access required.") }
            )
        }
    }

    fun toggleWorldFeatured(world: VirtualWorld) {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val target = !world.featured
            val res = adminRepo.updateWorldModeration(
                role, world.id, mapOf("featured" to target),
                "TOGGLE_WORLD_FEATURED", "Set '${world.title}' featured=$target"
            )
            _statusMessage.value = res.fold(
                onSuccess = { if (target) "World featured on Universe Map." else "Removed from featured." },
                onFailure = { it.userFacingFirestoreMessage("Failed to update world.") }
            )
        }
    }

    fun toggleWorldPortalVisibility(world: VirtualWorld) {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val target = !world.portalVisible
            val res = adminRepo.updateWorldModeration(
                role, world.id, mapOf("portalVisible" to target),
                "TOGGLE_PORTAL_VISIBILITY", "Set '${world.title}' portalVisible=$target"
            )
            _statusMessage.value = res.fold(
                onSuccess = { if (target) "Portal visible on map." else "Portal hidden from map." },
                onFailure = { it.userFacingFirestoreMessage("Failed to update portal visibility.") }
            )
        }
    }

    fun setWorldStatus(world: VirtualWorld, status: String, approvalStatus: String) {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val res = adminRepo.updateWorldModeration(
                role, world.id,
                mapOf("status" to status, "approvalStatus" to approvalStatus),
                "MODERATE_WORLD", "Set '${world.title}' status=$status approval=$approvalStatus"
            )
            _statusMessage.value = res.fold(
                onSuccess = { "World updated to $status / $approvalStatus." },
                onFailure = { it.userFacingFirestoreMessage("Failed to moderate world.") }
            )
        }
    }

    fun moderateCreatorWorld(world: CreatorWorld, status: String, featured: Boolean) {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val res = adminRepo.updateCreatorWorldAdminStatus(role, world.id, status, featured)
            _statusMessage.value = res.fold(
                onSuccess = { "Creator world '${world.title}' set to $status." },
                onFailure = { it.userFacingFirestoreMessage("Failed to moderate creator world.") }
            )
        }
    }

    fun fulfillOrder(order: OrderRequest) {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val res = adminRepo.fulfillOrderRequest(role, order)
            _statusMessage.value = res.fold(
                onSuccess = { "Order '${order.itemTitle}' fulfilled." },
                onFailure = { it.userFacingFirestoreMessage("Finance Admin access required.") }
            )
        }
    }

    fun rejectOrder(order: OrderRequest) {
        val role = currentRole() ?: return
        viewModelScope.launch {
            val res = adminRepo.rejectOrderRequest(role, order)
            _statusMessage.value = res.fold(
                onSuccess = { "Order '${order.itemTitle}' rejected." },
                onFailure = { it.userFacingFirestoreMessage("Finance Admin access required.") }
            )
        }
    }
}
