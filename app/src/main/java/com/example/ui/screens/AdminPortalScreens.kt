package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.UiState
import com.example.data.model.AdminRole
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraEmptyState
import com.example.ui.components.VyoraErrorState
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraLoadingState
import com.example.ui.components.VyoraPrimaryButton
import com.example.ui.components.VyoraSearchBar
import com.example.ui.components.VyoraStatTile
import com.example.ui.theme.AmberFlare
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.VipGold
import com.example.viewmodel.AdminAccessState
import com.example.viewmodel.AdminViewModel

enum class AdminSection(val label: String) {
    DASHBOARD("Dashboard"),
    USERS("Users"),
    MODERATION("Moderation"),
    SAFETY_CENTER("Safety Center"),
    MEMBERSHIPS("Memberships"),
    FINANCE("Finance"),
    MARKETPLACE("Marketplace"),
    AI_MANAGEMENT("AI Management"),
    MISSIONS("Missions"),
    UNIVERSE("Universe"),
    LIVE_EVENTS("Live Events"),
    NOTIFICATIONS("Notifications"),
    ANALYTICS("Analytics"),
    ADMIN_ROLES("Admin Roles"),
    AUDIT_LOGS("Audit Logs"),
    APP_SETTINGS("App Settings")
}

private fun allowedSectionsFor(role: AdminRole): List<AdminSection> = when (role) {
    AdminRole.SUPER_ADMIN -> AdminSection.entries
    AdminRole.MODERATOR -> listOf(
        AdminSection.DASHBOARD,
        AdminSection.USERS,
        AdminSection.MODERATION,
        AdminSection.SAFETY_CENTER,
        AdminSection.MARKETPLACE,
        AdminSection.MISSIONS,
        AdminSection.UNIVERSE,
        AdminSection.LIVE_EVENTS,
        AdminSection.AUDIT_LOGS
    )
    AdminRole.SUPPORT_ADMIN -> listOf(
        AdminSection.DASHBOARD,
        AdminSection.USERS,
        AdminSection.SAFETY_CENTER,
        AdminSection.MEMBERSHIPS,
        AdminSection.NOTIFICATIONS
    )
    AdminRole.FINANCE_ADMIN -> listOf(
        AdminSection.DASHBOARD,
        AdminSection.MEMBERSHIPS,
        AdminSection.FINANCE,
        AdminSection.ANALYTICS,
        AdminSection.AUDIT_LOGS
    )
}

@Composable
fun AdminPortalScreen(
    adminViewModel: AdminViewModel,
    onBack: () -> Unit,
    onSignOut: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    val accessState by adminViewModel.accessState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        adminViewModel.verifyAccess()
    }

    when (val state = accessState) {
        is AdminAccessState.Checking -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text("Admin Portal Gate", style = MaterialTheme.typography.headlineMedium)
                }
                VyoraLoadingState("Verifying access...")
            }
        }
        is AdminAccessState.Denied -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text("Admin Login", style = MaterialTheme.typography.headlineMedium)
                }
                VyoraGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Block,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Access Denied", style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "You do not have permission to view this area.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    VyoraPrimaryButton(
                        text = "Re-check Authorization",
                        onClick = { adminViewModel.verifyAccess() },
                        modifier = Modifier.testTag("admin_recheck_button")
                    )
                }
            }
        }
        is AdminAccessState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text("Admin Login", style = MaterialTheme.typography.headlineMedium)
                }
                VyoraErrorState(message = state.message, onRetry = { adminViewModel.verifyAccess() })
            }
        }
        is AdminAccessState.Authorized -> {
            AdminDashboardShell(
                role = state.role,
                viewModel = adminViewModel,
                onBack = onBack,
                onSignOut = onSignOut
            )
        }
    }
}

@Composable
private fun AdminDashboardShell(
    role: AdminRole,
    viewModel: AdminViewModel,
    onBack: () -> Unit,
    onSignOut: (() -> Unit)? = null
) {
    val allowedSections = remember(role) { allowedSectionsFor(role) }
    var section by remember(role) { mutableStateOf(allowedSections.first()) }
    var searchQuery by remember(section) { mutableStateOf("") }
    var page by remember(section, searchQuery) { mutableIntStateOf(0) }
    val pageSize = 10

    val usersState by viewModel.users.collectAsStateWithLifecycle()
    val reportsState by viewModel.reports.collectAsStateWithLifecycle()
    val membershipsState by viewModel.memberships.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactions.collectAsStateWithLifecycle()
    val orderRequestsState by viewModel.orderRequests.collectAsStateWithLifecycle()
    val marketplaceState by viewModel.marketplace.collectAsStateWithLifecycle()
    val creatorItemsState by viewModel.creatorItems.collectAsStateWithLifecycle()
    val eventsState by viewModel.liveEvents.collectAsStateWithLifecycle()
    val missionsState by viewModel.missions.collectAsStateWithLifecycle()
    val mysteriesState by viewModel.mysteryCases.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsers.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogs.collectAsStateWithLifecycle()
    val settingsState by viewModel.appSettings.collectAsStateWithLifecycle()
    val flagsState by viewModel.featureFlags.collectAsStateWithLifecycle()
    val postsState by viewModel.posts.collectAsStateWithLifecycle()
    val appealsState by viewModel.appeals.collectAsStateWithLifecycle()
    val allWorldsState by viewModel.allWorlds.collectAsStateWithLifecycle()
    val allCreatorWorldsState by viewModel.allCreatorWorlds.collectAsStateWithLifecycle()
    val worldCategoriesState by viewModel.worldCategories.collectAsStateWithLifecycle()
    val allVisitsState by viewModel.allVisits.collectAsStateWithLifecycle()
    val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()
    var reportTypeFilter by remember { mutableStateOf("ALL") }

    var evTitle by remember { mutableStateOf("") }
    var evDesc by remember { mutableStateOf("") }
    var mystTitle by remember { mutableStateOf("") }
    var mystSyn by remember { mutableStateOf("") }
    var notifUid by remember { mutableStateOf("") }
    var notifTitle by remember { mutableStateOf("") }
    var notifBody by remember { mutableStateOf("") }
    var catKey by remember { mutableStateOf("") }
    var catName by remember { mutableStateOf("") }
    var catZone by remember { mutableStateOf("SOCIAL_GALAXY") }
    var catDesc by remember { mutableStateOf("") }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useSidebar = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useSidebar) {
                Column(
                    modifier = Modifier
                        .width(204.dp)
                        .fillMaxHeight()
                        .background(ObsidianSurface.copy(alpha = 0.94f))
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 14.dp, horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = CyanHighlight)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("VYORA", style = MaterialTheme.typography.titleMedium)
                            Text(role.label, style = MaterialTheme.typography.labelSmall, color = ElectricViolet)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    allowedSections.forEach { sec ->
                        val active = sec == section
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) ElectricViolet.copy(alpha = 0.28f) else Color.Transparent)
                                .clickable { section = sec }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sec.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) CyanHighlight else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit Admin")
                            }
                            Column {
                                Text(section.label, style = MaterialTheme.typography.headlineMedium)
                                VyoraBadge(label = role.label, color = ElectricViolet)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = CyanHighlight)
                            if (onSignOut != null) {
                                IconButton(
                                    onClick = onSignOut,
                                    modifier = Modifier.testTag("admin_logout_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = "Secure Admin Logout",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                if (statusMsg != null) {
                    item {
                        VyoraGlassCard(borderColor = EmeraldPulse.copy(alpha = 0.6f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(statusMsg!!, style = MaterialTheme.typography.bodySmall, color = EmeraldPulse, modifier = Modifier.weight(1f))
                                TextButton(onClick = { viewModel.clearMessage() }) { Text("OK") }
                            }
                        }
                    }
                }

                if (!useSidebar) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            allowedSections.forEach { sec ->
                                FilterChip(
                                    selected = section == sec,
                                    onClick = { section = sec },
                                    label = { Text(sec.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                                        selectedLabelColor = CyanHighlight
                                    )
                                )
                            }
                        }
                    }
                }

                when (section) {
                    AdminSection.DASHBOARD -> {
                        val uCount = (usersState as? UiState.Success)?.data?.size ?: 0
                        val rCount = (reportsState as? UiState.Success)?.data?.count { it.status == "OPEN" } ?: 0
                        val mCount = (missionsState as? UiState.Success)?.data?.size ?: 0
                        val eCount = (eventsState as? UiState.Success)?.data?.size ?: 0
                        val pCount = (postsState as? UiState.Success)?.data?.size ?: 0
                        val aCount = (appealsState as? UiState.Success)?.data?.count { it.status == "OPEN" } ?: 0
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                VyoraStatTile("Users", "$uCount", ElectricViolet, Modifier.weight(1f))
                                VyoraStatTile("Open Reports", "$rCount", AmberFlare, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                VyoraStatTile("Social Posts", "$pCount", EmeraldPulse, Modifier.weight(1f))
                                VyoraStatTile("Open Appeals", "$aCount", VipGold, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                VyoraStatTile("Missions", "$mCount", ElectricBlue, Modifier.weight(1f))
                                VyoraStatTile("Live Events", "$eCount", CyanHighlight, Modifier.weight(1f))
                            }
                        }
                        item {
                            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = EmeraldPulse)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Role-Gated Command Console", style = MaterialTheme.typography.titleMedium)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "Showing ${allowedSections.size} modules permitted for ${role.label}. " +
                                        "Every metric reflects live Firestore documents. Admin mutations append immutable `admin_audit_logs`.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    AdminSection.USERS -> {
                        item {
                            VyoraSearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = "Filter users by name, email, or tier..."
                            )
                        }
                        when (val s = usersState) {
                            is UiState.Loading -> item { VyoraLoadingState() }
                            is UiState.Error -> item { VyoraErrorState(s.message) }
                            is UiState.Success -> {
                                val filtered = s.data.filter {
                                    searchQuery.isBlank() ||
                                        it.displayName.contains(searchQuery, ignoreCase = true) ||
                                        it.email.contains(searchQuery, ignoreCase = true) ||
                                        it.membershipTier.contains(searchQuery, ignoreCase = true)
                                }
                                val pageCount = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
                                val safePage = page.coerceIn(0, pageCount - 1)
                                val slice = filtered.drop(safePage * pageSize).take(pageSize)
                                if (slice.isEmpty()) {
                                    item { VyoraEmptyState("No Matching Users", "Adjust your filter or wait for users to register.") }
                                } else {
                                    items(slice, key = { it.id }) { u ->
                                        VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(u.displayName, style = MaterialTheme.typography.titleMedium)
                                                    Text(u.email.ifBlank { u.userId }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                VyoraBadge(label = u.status, color = if (u.status == "ACTIVE") EmeraldPulse else AmberFlare)
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                VyoraBadge(label = u.membershipTier, color = ElectricViolet)
                                                TextButton(onClick = { viewModel.updateUserStatus(u.userId, if (u.status == "ACTIVE") "SUSPENDED" else "ACTIVE") }) {
                                                    Text(if (u.status == "ACTIVE") "Suspend" else "Restore", color = CyanHighlight)
                                                }
                                            }
                                        }
                                    }
                                    if (pageCount > 1) {
                                        item {
                                            PaginationBar(
                                                page = safePage,
                                                pageCount = pageCount,
                                                onPrev = { page = (safePage - 1).coerceAtLeast(0) },
                                                onNext = { page = (safePage + 1).coerceAtMost(pageCount - 1) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminSection.MODERATION -> {
                        item {
                            VyoraGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = CyanHighlight.copy(alpha = 0.45f)) {
                                Text(
                                    "Privacy Guardrail: Private user chats cannot be freely browsed by admins. Only explicitly reported message tickets appear below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CyanHighlight
                                )
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("ALL", "user", "post", "message", "world").forEach { filter ->
                                    FilterChip(
                                        selected = reportTypeFilter == filter,
                                        onClick = { reportTypeFilter = filter },
                                        label = { Text(filter.replaceFirstChar { it.uppercase() }) }
                                    )
                                }
                            }
                        }
                        item {
                            VyoraSearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = "Search reports by type or reason..."
                            )
                        }
                        when (val s = reportsState) {
                            is UiState.Loading -> item { VyoraLoadingState() }
                            is UiState.Error -> item { VyoraErrorState(s.message) }
                            is UiState.Success -> {
                                val filtered = s.data.filter { rep ->
                                    (reportTypeFilter == "ALL" || rep.targetType.equals(reportTypeFilter, ignoreCase = true)) &&
                                        (searchQuery.isBlank() ||
                                            rep.targetType.contains(searchQuery, ignoreCase = true) ||
                                            rep.reason.contains(searchQuery, ignoreCase = true) ||
                                            rep.status.contains(searchQuery, ignoreCase = true))
                                }
                                val pageCount = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
                                val safePage = page.coerceIn(0, pageCount - 1)
                                val slice = filtered.drop(safePage * pageSize).take(pageSize)
                                if (slice.isEmpty()) {
                                    item { VyoraEmptyState("Queue Clear", "No matching moderation reports.") }
                                } else {
                                    items(slice, key = { it.id }) { rep ->
                                        VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("${rep.targetType}: ${rep.reason}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                                VyoraBadge(label = rep.status, color = AmberFlare)
                                            }
                                            if (rep.status != "RESOLVED") {
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    TextButton(onClick = { viewModel.resolveReport(rep.id, "RESOLVED") }) {
                                                        Text("Resolve", color = EmeraldPulse)
                                                    }
                                                    TextButton(onClick = { viewModel.resolveReport(rep.id, "DISMISSED") }) {
                                                        Text("Dismiss", color = CyanHighlight)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (pageCount > 1) {
                                        item {
                                            PaginationBar(
                                                page = safePage,
                                                pageCount = pageCount,
                                                onPrev = { page = (safePage - 1).coerceAtLeast(0) },
                                                onNext = { page = (safePage + 1).coerceAtMost(pageCount - 1) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminSection.SAFETY_CENTER -> {
                        val openReports = (reportsState as? UiState.Success)?.data?.count { it.status == "OPEN" } ?: 0
                        val suspendedUsers = (usersState as? UiState.Success)?.data?.count { it.status == "SUSPENDED" } ?: 0
                        val openAppeals = (appealsState as? UiState.Success)?.data?.count { it.status == "OPEN" } ?: 0
                        val postsList = (postsState as? UiState.Success)?.data.orEmpty()
                        val appealsList = (appealsState as? UiState.Success)?.data.orEmpty()
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                VyoraStatTile("Open Alerts", "$openReports", AmberFlare, Modifier.weight(1f))
                                VyoraStatTile("Suspended", "$suspendedUsers", ElectricViolet, Modifier.weight(1f))
                                VyoraStatTile("Appeals", "$openAppeals", CyanHighlight, Modifier.weight(1f))
                            }
                        }
                        item {
                            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Security, contentDescription = null, tint = EmeraldPulse)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Safety Center Posture", style = MaterialTheme.typography.titleMedium)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "All moderation actions append immutable `admin_audit_logs`. Private chats are strictly member-only and never exposed for unrestricted browsing.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        item { Text("Social Post Moderation (${postsList.size})", style = MaterialTheme.typography.titleMedium) }
                        if (postsList.isEmpty()) {
                            item { VyoraEmptyState("No Posts", "Community posts appear here for moderation review.") }
                        } else {
                            items(postsList.take(20), key = { "post_${it.id}" }) { post ->
                                VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("@${post.authorHandle} • ${post.postType}", style = MaterialTheme.typography.labelLarge, color = CyanHighlight)
                                            Text(post.content, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                        VyoraBadge(
                                            label = post.status,
                                            color = if (post.status == "ACTIVE") EmeraldPulse else AmberFlare
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            viewModel.hideOrRestorePost(post.id, if (post.status == "ACTIVE") "HIDDEN" else "ACTIVE")
                                        }
                                    ) {
                                        Text(
                                            if (post.status == "ACTIVE") "Hide Post" else "Restore Post",
                                            color = if (post.status == "ACTIVE") AmberFlare else EmeraldPulse
                                        )
                                    }
                                }
                            }
                        }
                        item { Text("User Appeals (${appealsList.size})", style = MaterialTheme.typography.titleMedium) }
                        if (appealsList.isEmpty()) {
                            item { VyoraEmptyState("No Appeals", "Moderation appeals submitted by users appear here.") }
                        } else {
                            items(appealsList, key = { "appeal_${it.id}" }) { appeal ->
                                VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("User: ${appeal.userId.take(8)}", style = MaterialTheme.typography.labelLarge)
                                        VyoraBadge(label = appeal.status, color = if (appeal.status == "OPEN") VipGold else CyanHighlight)
                                    }
                                    Text(appeal.reason, style = MaterialTheme.typography.bodySmall)
                                    if (appeal.status == "OPEN") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(onClick = { viewModel.resolveAppeal(appeal.id, "APPROVED", "Reviewed and approved by moderator.") }) {
                                                Text("Approve", color = EmeraldPulse)
                                            }
                                            TextButton(onClick = { viewModel.resolveAppeal(appeal.id, "REJECTED", "Action upheld after review.") }) {
                                                Text("Reject", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminSection.MEMBERSHIPS -> {
                        when (val s = membershipsState) {
                            is UiState.Loading -> item { VyoraLoadingState() }
                            is UiState.Error -> item { VyoraErrorState(s.message) }
                            is UiState.Success -> {
                                if (s.data.isEmpty()) item { VyoraEmptyState("No Memberships", "Server-verified Google Play subscriptions appear here.") }
                                else items(s.data, key = { it.id }) { m ->
                                    VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text("User: ${m.userId}", style = MaterialTheme.typography.titleMedium)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            VyoraBadge(label = m.tier, color = VipGold)
                                            VyoraBadge(label = if (m.verified) "VERIFIED" else "UNVERIFIED", color = EmeraldPulse)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminSection.FINANCE -> {
                        item { Text("Order Verification Queue", style = MaterialTheme.typography.titleMedium) }
                        when (val o = orderRequestsState) {
                            is UiState.Loading -> item { VyoraLoadingState() }
                            is UiState.Error -> item { VyoraErrorState(o.message) }
                            is UiState.Success -> {
                                if (o.data.isEmpty()) {
                                    item { VyoraEmptyState("No Order Requests", "Submitted store, membership & credit orders appear here for Finance review.") }
                                } else {
                                    items(o.data, key = { it.id }) { order ->
                                        VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(order.itemTitle, style = MaterialTheme.typography.titleMedium)
                                                    Text(
                                                        "${order.kind} • ${order.userDisplayName.ifBlank { order.userId.take(6) }}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    val priceText = if (order.amountCents > 0L) "$${"%.2f".format(order.amountCents / 100.0)}" else "${order.priceCredits} CR"
                                                    Text(priceText, style = MaterialTheme.typography.labelSmall, color = CyanHighlight)
                                                    if (order.paymentRef.isNotBlank()) {
                                                        Text("Ref: ${order.paymentRef}", style = MaterialTheme.typography.labelSmall, color = VipGold)
                                                    }
                                                }
                                                VyoraBadge(
                                                    label = order.status,
                                                    color = when (order.status) {
                                                        "FULFILLED" -> EmeraldPulse
                                                        "REJECTED" -> MaterialTheme.colorScheme.error
                                                        else -> AmberFlare
                                                    }
                                                )
                                            }
                                            if (order.status == "PENDING_VERIFICATION" && (role == AdminRole.FINANCE_ADMIN || role == AdminRole.SUPER_ADMIN)) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    TextButton(onClick = { viewModel.fulfillOrder(order) }) {
                                                        Text("Fulfill", color = EmeraldPulse)
                                                    }
                                                    TextButton(onClick = { viewModel.rejectOrder(order) }) {
                                                        Text("Reject", color = MaterialTheme.colorScheme.error)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item { Text("Verified Transactions", style = MaterialTheme.typography.titleMedium) }
                        when (val s = transactionsState) {
                            is UiState.Loading -> item { VyoraLoadingState() }
                            is UiState.Error -> item { VyoraErrorState(s.message) }
                            is UiState.Success -> {
                                if (s.data.isEmpty()) item { VyoraEmptyState("No Verified Transactions", "Ledger is strictly immutable and Finance/Server write-only.") }
                                else items(s.data, key = { it.id }) { tx ->
                                    VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("${tx.kind} • ${tx.provider}", style = MaterialTheme.typography.titleMedium)
                                            VyoraBadge(label = tx.status, color = EmeraldPulse)
                                        }
                                        Text(
                                            "${tx.amountCents / 100.0} ${tx.currency} • Ref: ${tx.referenceId}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanHighlight
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AdminSection.MARKETPLACE -> {
                        item { Text("Pending Creator Items", style = MaterialTheme.typography.titleMedium) }
                        when (val s = creatorItemsState) {
                            is UiState.Loading -> item { VyoraLoadingState() }
                            is UiState.Error -> item { VyoraErrorState(s.message) }
                            is UiState.Success -> {
                                val pending = s.data.filter { it.status == "SUBMITTED" }
                                if (pending.isEmpty()) item { VyoraEmptyState("No Pending Items", "Creator submissions awaiting review appear here.") }
                                else items(pending, key = { it.id }) { item ->
                                    VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                                Text("${item.category} • ${item.priceCredits} CR", style = MaterialTheme.typography.bodySmall)
                                            }
                                            TextButton(onClick = { viewModel.approveCreatorItem(item) }) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldPulse)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Approve", color = EmeraldPulse)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        val activeCount = (marketplaceState as? UiState.Success)?.data?.size ?: 0
                        item { VyoraStatTile("Live Listings", "$activeCount", CyanHighlight) }
                    }

                    AdminSection.AI_MANAGEMENT -> {
                        item {
                            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                VyoraBadge(label = "FIREBASE AI LOGIC", color = CyanHighlight)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Gemini Model Policy", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Primary: gemini-4-hydrogen (ThinkingLevel.LOW)\n" +
                                        "Fallback: gemini-3.5-flash-lite (ThinkingLevel.MINIMAL)\n" +
                                        "Attestation: Firebase App Check (Debug / reCAPTCHA Enterprise)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    AdminSection.MISSIONS -> {
                        item {
                            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Publish Mystery Case", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = mystTitle,
                                    onValueChange = { mystTitle = it },
                                    label = { Text("Case Title") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = vyoraTextFieldColors()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = mystSyn,
                                    onValueChange = { mystSyn = it },
                                    label = { Text("Synopsis") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = vyoraTextFieldColors()
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                VyoraPrimaryButton(
                                    text = "Publish Mystery",
                                    enabled = mystTitle.trim().length >= 2 && mystSyn.trim().length >= 4,
                                    onClick = {
                                        viewModel.createMysteryCase(mystTitle, mystSyn, "VANGUARD", 400L, 4L)
                                        mystTitle = ""
                                        mystSyn = ""
                                    }
                                )
                            }
                        }
                        val mystCount = (mysteriesState as? UiState.Success)?.data?.size ?: 0
                        item { VyoraStatTile("Published Mysteries", "$mystCount", ElectricViolet) }
                    }

                    AdminSection.LIVE_EVENTS -> {
                        item {
                            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Schedule Live Event", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = evTitle,
                                    onValueChange = { evTitle = it },
                                    label = { Text("Event Title") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = vyoraTextFieldColors()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = evDesc,
                                    onValueChange = { evDesc = it },
                                    label = { Text("Description") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = vyoraTextFieldColors()
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                VyoraPrimaryButton(
                                    text = "Publish Live Event",
                                    icon = Icons.Rounded.Event,
                                    enabled = evTitle.trim().length >= 2 && evDesc.trim().length >= 4,
                                    onClick = {
                                        viewModel.createLiveEvent(evTitle, evDesc, "Summit", "LIVE")
                                        evTitle = ""
                                        evDesc = ""
                                    }
                                )
                            }
                        }
                        when (val s = eventsState) {
                            is UiState.Success -> items(s.data, key = { it.id }) { ev ->
                                VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(ev.title, style = MaterialTheme.typography.titleMedium)
                                    VyoraBadge(label = ev.status, color = EmeraldPulse)
                                }
                            }
                            else -> Unit
                        }
                    }

                    AdminSection.NOTIFICATIONS -> {
                        item {
                            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Send User Notification", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = notifUid,
                                    onValueChange = { notifUid = it },
                                    label = { Text("Recipient UID") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = vyoraTextFieldColors()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = notifTitle,
                                    onValueChange = { notifTitle = it },
                                    label = { Text("Title") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = vyoraTextFieldColors()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = notifBody,
                                    onValueChange = { notifBody = it },
                                    label = { Text("Message Body") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = vyoraTextFieldColors()
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                VyoraPrimaryButton(
                                    text = "Send Notification",
                                    enabled = notifUid.isNotBlank() && notifTitle.isNotBlank() && notifBody.isNotBlank(),
                                    onClick = {
                                        viewModel.sendNotification(notifUid, notifTitle, notifBody)
                                        notifTitle = ""
                                        notifBody = ""
                                    }
                                )
                            }
                        }
                    }

                    AdminSection.ANALYTICS -> {
                        val chartData = listOf(
                            Triple("Users", (usersState as? UiState.Success)?.data?.size ?: 0, ElectricViolet),
                            Triple("Missions", (missionsState as? UiState.Success)?.data?.size ?: 0, ElectricBlue),
                            Triple("Mystery", (mysteriesState as? UiState.Success)?.data?.size ?: 0, VipGold),
                            Triple("Reports", (reportsState as? UiState.Success)?.data?.size ?: 0, AmberFlare),
                            Triple("Events", (eventsState as? UiState.Success)?.data?.size ?: 0, CyanHighlight),
                            Triple("Tx", (transactionsState as? UiState.Success)?.data?.size ?: 0, EmeraldPulse),
                            Triple("Logs", (auditLogsState as? UiState.Success)?.data?.size ?: 0, ElectricViolet)
                        )
                        item {
                            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Analytics, contentDescription = null, tint = CyanHighlight)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Live Collection Distribution", style = MaterialTheme.typography.titleLarge)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Strictly live Firestore document counts. Zero fabricated revenue or usage figures.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                LiveBarChart(bars = chartData)
                            }
                        }
                    }

                    AdminSection.ADMIN_ROLES -> {
                        when (val s = adminUsersState) {
                            is UiState.Loading -> item { VyoraLoadingState() }
                            is UiState.Error -> item { VyoraErrorState(s.message) }
                            is UiState.Success -> {
                                if (s.data.isEmpty()) item { VyoraEmptyState("Bootstrap Mode", "No additional rows in admin_users yet.") }
                                else items(s.data, key = { it.id }) { a ->
                                    VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(a.displayName, style = MaterialTheme.typography.titleMedium)
                                            VyoraBadge(label = a.role, color = ElectricViolet)
                                        }
                                        Text(a.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    AdminSection.AUDIT_LOGS -> {
                        item {
                            VyoraSearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = "Search audit logs by action or role..."
                            )
                        }
                        when (val s = auditLogsState) {
                            is UiState.Loading -> item { VyoraLoadingState() }
                            is UiState.Error -> item { VyoraErrorState(s.message) }
                            is UiState.Success -> {
                                val filtered = s.data.filter {
                                    searchQuery.isBlank() ||
                                        it.action.contains(searchQuery, ignoreCase = true) ||
                                        it.actorRole.contains(searchQuery, ignoreCase = true) ||
                                        it.summary.contains(searchQuery, ignoreCase = true)
                                }
                                val pageCount = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
                                val safePage = page.coerceIn(0, pageCount - 1)
                                val slice = filtered.drop(safePage * pageSize).take(pageSize)
                                if (slice.isEmpty()) {
                                    item { VyoraEmptyState("No Audit Entries", "Admin actions automatically append here.") }
                                } else {
                                    items(slice, key = { it.id }) { log ->
                                        VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(log.action, style = MaterialTheme.typography.labelLarge, color = CyanHighlight)
                                                VyoraBadge(label = log.actorRole, color = ElectricViolet)
                                            }
                                            Text(log.summary, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    if (pageCount > 1) {
                                        item {
                                            PaginationBar(
                                                page = safePage,
                                                pageCount = pageCount,
                                                onPrev = { page = (safePage - 1).coerceAtLeast(0) },
                                                onNext = { page = (safePage + 1).coerceAtMost(pageCount - 1) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminSection.APP_SETTINGS -> {
                        item { Text("Feature Flags", style = MaterialTheme.typography.titleMedium) }
                        when (val s = flagsState) {
                            is UiState.Loading -> item { VyoraLoadingState() }
                            is UiState.Error -> item { VyoraErrorState(s.message) }
                            is UiState.Success -> {
                                if (s.data.isEmpty()) item { VyoraEmptyState("No Feature Flags", "Super Admins can define rollout toggles in Firestore.") }
                                else items(s.data, key = { it.id }) { flag ->
                                    VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(flag.label, style = MaterialTheme.typography.titleMedium)
                                                Text(flag.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Switch(
                                                checked = flag.enabled,
                                                onCheckedChange = { viewModel.toggleFeatureFlag(flag) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        when (val s = settingsState) {
                            is UiState.Success -> items(s.data, key = { it.id }) { st ->
                                VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(st.label, style = MaterialTheme.typography.titleMedium)
                                    Text(st.value, style = MaterialTheme.typography.labelSmall, color = CyanHighlight)
                                }
                            }
                            else -> Unit
                        }
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Production Launch Checklist (Staff Only)", style = MaterialTheme.typography.titleMedium, color = VipGold)
                            Spacer(modifier = Modifier.height(6.dp))
                            VyoraGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = VipGold.copy(alpha = 0.45f)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        "Google Play Billing SKUs" to "Create subscription & credit pack products in Play Console and attach real PlayBillingGateway + server receipt verification.",
                                        "Background Push Sender" to "Deploy a Cloud Function / FCM sender watching notifications -> user_devices.fcmToken for killed-app delivery.",
                                        "Phone OTP & SHA Fingerprints" to "Add release SHA-1 / SHA-256 fingerprints and enable Phone Auth in Firebase Console for SMS OTP.",
                                        "Release Signing & Cloud Storage" to "Configure upload keystore secrets outside git and enable Firebase Storage bucket rules if moving off chunked media.",
                                        "In-App Complete" to "Atomic Finance transactions, chunked HD media sync, system tray alerts, live 2.5D multiplayer world, backup rules & legal dialogs are active."
                                    ).forEach { (title, desc) ->
                                        Column {
                                            Text("• $title", style = MaterialTheme.typography.labelLarge, color = CyanHighlight)
                                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdminSection.UNIVERSE -> {
                        val worlds = (allWorldsState as? UiState.Success)?.data.orEmpty()
                        val cWorlds = (allCreatorWorldsState as? UiState.Success)?.data.orEmpty()
                        val cats = (worldCategoriesState as? UiState.Success)?.data.orEmpty()
                        val visits = (allVisitsState as? UiState.Success)?.data.orEmpty()
                        val totalDurationMin = visits.sumOf { it.durationSeconds } / 60L

                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                VyoraStatTile("Worlds", "${worlds.size}", ElectricViolet, Modifier.weight(1f))
                                VyoraStatTile("Visits", "${visits.size}", CyanHighlight, Modifier.weight(1f))
                                VyoraStatTile("Minutes", "$totalDurationMin", EmeraldPulse, Modifier.weight(1f))
                            }
                        }
                        item {
                            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Add / Update World Category", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(value = catKey, onValueChange = { catKey = it }, label = { Text("Category Key (e.g. sci_fi_hub)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(value = catName, onValueChange = { catName = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(value = catDesc, onValueChange = { catDesc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    com.example.data.model.UniverseZone.entries.forEach { z ->
                                        FilterChip(selected = catZone == z.id, onClick = { catZone = z.id }, label = { Text(z.title) })
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                VyoraPrimaryButton(
                                    text = "Save Category",
                                    onClick = {
                                        if (catKey.isNotBlank() && catName.isNotBlank()) {
                                            viewModel.upsertWorldCategory(catKey.trim().lowercase().replace(' ', '_'), catName.trim(), catZone, catDesc.trim())
                                            catKey = ""
                                            catName = ""
                                            catDesc = ""
                                        }
                                    },
                                    modifier = Modifier.testTag("admin_save_category_button")
                                )
                            }
                        }
                        if (cats.isNotEmpty()) {
                            item { Text("Active Categories (${cats.size})", style = MaterialTheme.typography.titleMedium) }
                            items(cats, key = { it.id }) { c ->
                                VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(c.name, style = MaterialTheme.typography.titleSmall)
                                            Text("${c.zoneKey} • ${c.description}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        VyoraBadge(label = if (c.enabled) "ON" else "OFF", color = if (c.enabled) EmeraldPulse else AmberFlare)
                                    }
                                }
                            }
                        }
                        item { Text("Virtual Worlds (${worlds.size})", style = MaterialTheme.typography.titleMedium) }
                        when (allWorldsState) {
                            is UiState.Loading -> item { VyoraLoadingState() }
                            is UiState.Error -> item { VyoraErrorState((allWorldsState as UiState.Error).message) }
                            is UiState.Success -> {
                                if (worlds.isEmpty()) item { VyoraEmptyState("No Worlds", "Published worlds appear here for moderation.") }
                                else items(worlds, key = { it.id }) { w ->
                                    VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(w.title.ifBlank { "Untitled" }, style = MaterialTheme.typography.titleMedium)
                                                Text("${w.category} • ${w.visibility} • ${w.visitCount} visits", style = MaterialTheme.typography.bodySmall, color = CyanHighlight)
                                            }
                                            VyoraBadge(label = w.approvalStatus, color = when (w.approvalStatus) {
                                                "APPROVED" -> EmeraldPulse
                                                "REJECTED" -> MaterialTheme.colorScheme.error
                                                else -> VipGold
                                            })
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(onClick = { viewModel.toggleWorldFeatured(w) }) {
                                                Text(if (w.featured) "Unfeature" else "Feature", color = VipGold)
                                            }
                                            TextButton(onClick = { viewModel.toggleWorldPortalVisibility(w) }) {
                                                Text(if (w.portalVisible) "Hide Portal" else "Show Portal", color = CyanHighlight)
                                            }
                                            TextButton(onClick = { viewModel.setWorldStatus(w, "ACTIVE", "APPROVED") }) {
                                                Text("Approve", color = EmeraldPulse)
                                            }
                                            TextButton(onClick = { viewModel.setWorldStatus(w, "SUSPENDED", "REJECTED") }) {
                                                Text("Suspend", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item { Text("Creator World Submissions (${cWorlds.size})", style = MaterialTheme.typography.titleMedium) }
                        items(cWorlds, key = { it.id }) { cw ->
                            VyoraGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cw.title, style = MaterialTheme.typography.titleSmall)
                                        Text("${cw.category} • ${cw.priceCredits} cr • ${cw.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row {
                                        TextButton(onClick = { viewModel.moderateCreatorWorld(cw, "APPROVED", cw.featured) }) {
                                            Text("Approve", color = EmeraldPulse)
                                        }
                                        TextButton(onClick = { viewModel.moderateCreatorWorld(cw, "REJECTED", false) }) {
                                            Text("Reject", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveBarChart(bars: List<Triple<String, Int, Color>>) {
    val maxVal = (bars.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
        ) {
            val count = bars.size.coerceAtLeast(1)
            val gap = 14.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(10f)
            val baseline = size.height - 6.dp.toPx()

            // Subtle baseline
            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(0f, baseline),
                end = Offset(size.width, baseline),
                strokeWidth = 1.5.dp.toPx()
            )

            bars.forEachIndexed { idx, (_, value, color) ->
                val x = idx * (barWidth + gap)
                val ratio = value.toFloat() / maxVal.toFloat()
                val h = (ratio * (baseline - 12.dp.toPx())).coerceAtLeast(6.dp.toPx())
                drawRoundRect(
                    color = color.copy(alpha = 0.85f),
                    topLeft = Offset(x, baseline - h),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            bars.forEach { (label, value, color) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("$value", style = MaterialTheme.typography.labelSmall, color = color)
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PaginationBar(
    page: Int,
    pageCount: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onPrev, enabled = page > 0) {
            Text("Previous", color = CyanHighlight)
        }
        Text(
            "Page ${page + 1} / $pageCount",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = onNext, enabled = page < pageCount - 1) {
            Text("Next", color = CyanHighlight)
        }
    }
}
