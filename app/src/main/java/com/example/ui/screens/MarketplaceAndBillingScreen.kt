package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.BillingAvailability
import com.example.core.PlayBillingGateway
import com.example.core.UiState
import com.example.core.UnconfiguredPlayBillingGateway
import com.example.data.model.MarketplaceListing
import com.example.data.model.OrderRequest
import com.example.data.model.OwnedItem
import com.example.data.model.VyoraCatalog
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraEmptyState
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraPrimaryButton
import com.example.ui.components.VyoraStatTile
import com.example.ui.theme.AmberFlare
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.VipGold

private enum class StoreTab(val label: String) {
    STORE("Store"),
    MEMBERSHIPS("Memberships"),
    CREDITS("Credits"),
    INVENTORY("Inventory"),
    ORDERS("My Orders")
}

@Composable
fun MarketplaceAndBillingScreen(
    currentUserName: String,
    membershipTier: String,
    creditsBalance: Long,
    marketplaceState: UiState<List<MarketplaceListing>>,
    ownedItemsState: UiState<List<OwnedItem>>,
    ordersState: UiState<List<OrderRequest>>,
    isBusy: Boolean,
    billingGateway: PlayBillingGateway = remember { UnconfiguredPlayBillingGateway() },
    onClaimFree: (MarketplaceListing) -> Unit,
    onSubmitOrder: (kind: String, itemId: String, title: String, category: String, priceCredits: Long, amountCents: Long, paymentRef: String) -> Unit,
    onToggleEquipped: (OwnedItem) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var tab by remember { mutableStateOf(StoreTab.STORE) }
    var paymentRefInput by remember { mutableStateOf("") }
    val billingStatus = remember(billingGateway) { billingGateway.availability() }
    val listings = (marketplaceState as? UiState.Success)?.data.orEmpty()
    val owned = (ownedItemsState as? UiState.Success)?.data.orEmpty()
    val ownedIds = remember(owned) { owned.map { it.itemId }.toSet() }
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("store_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Marketplace & Pass", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text("Digital items, upgrades & verified orders", style = MaterialTheme.typography.labelSmall, color = CyanHighlight)
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VyoraStatTile("Tier", membershipTier, VipGold, Modifier.weight(1f))
                VyoraStatTile("Credits", "$creditsBalance", CyanHighlight, Modifier.weight(1f))
                VyoraStatTile("Owned", "${owned.size}", EmeraldPulse, Modifier.weight(1f))
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StoreTab.entries.forEach { st ->
                    FilterChip(
                        selected = tab == st,
                        onClick = { tab = st },
                        label = { Text(st.label) },
                        modifier = Modifier.testTag("store_tab_${st.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                            selectedLabelColor = CyanHighlight
                        )
                    )
                }
            }
        }

        when (tab) {
            StoreTab.STORE -> {
                if (listings.isEmpty()) {
                    item {
                        VyoraEmptyState(
                            title = "Marketplace Opening Soon",
                            subtitle = "New creator wearables, world packs, and collectibles appear here once published.",
                            icon = Icons.Rounded.ShoppingBag
                        )
                    }
                } else {
                    items(listings, key = { it.id }) { item ->
                        val isOwned = item.id in ownedIds
                        VyoraGlassCard(borderColor = if (isOwned) EmeraldPulse.copy(alpha = 0.55f) else ElectricViolet.copy(alpha = 0.4f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(item.category, style = MaterialTheme.typography.labelSmall, color = CyanHighlight)
                                }
                                VyoraBadge(
                                    label = if (item.priceCredits == 0L) "FREE" else "${item.priceCredits} CR",
                                    color = if (item.priceCredits == 0L) EmeraldPulse else VipGold
                                )
                            }
                            if (item.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            if (isOwned) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldPulse)
                                    Text("Already in Inventory", style = MaterialTheme.typography.labelLarge, color = EmeraldPulse)
                                }
                            } else if (item.priceCredits == 0L) {
                                VyoraPrimaryButton(
                                    text = "Claim Free Item",
                                    loading = isBusy,
                                    onClick = { onClaimFree(item) },
                                    modifier = Modifier.testTag("store_claim_${item.id}")
                                )
                            } else {
                                VyoraPrimaryButton(
                                    text = "Request Checkout (${item.priceCredits} CR)",
                                    loading = isBusy,
                                    onClick = {
                                        onSubmitOrder("MARKETPLACE", item.id, item.title, item.category, item.priceCredits, 0L, "")
                                    },
                                    modifier = Modifier.testTag("store_buy_${item.id}")
                                )
                            }
                        }
                    }
                }
            }

            StoreTab.MEMBERSHIPS -> {
                item {
                    VyoraGlassCard(borderColor = VipGold.copy(alpha = 0.5f)) {
                        val notice = when (billingStatus) {
                            is BillingAvailability.Ready -> "Checkout is ready. Verified orders activate immediately upon confirmation."
                            is BillingAvailability.NotConfigured -> billingStatus.reason
                        }
                        Text(notice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = paymentRefInput,
                            onValueChange = { paymentRefInput = it.take(120) },
                            label = { Text("Optional Payment Reference") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("billing_payment_ref_input"),
                            colors = vyoraTextFieldColors()
                        )
                    }
                }
                items(VyoraCatalog.membershipPlans, key = { it.tier }) { plan ->
                    val current = membershipTier == plan.tier
                    VyoraGlassCard(borderColor = if (current) EmeraldPulse.copy(alpha = 0.65f) else VipGold.copy(alpha = 0.45f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = VipGold)
                                Column {
                                    Text(plan.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                    Text(plan.priceLabel, style = MaterialTheme.typography.labelMedium, color = VipGold)
                                }
                            }
                            if (current) VyoraBadge(label = "ACTIVE", color = EmeraldPulse)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        plan.perks.forEach { perk ->
                            Text("• $perk", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!current) {
                            Spacer(modifier = Modifier.height(10.dp))
                            VyoraPrimaryButton(
                                text = "Request ${plan.title}",
                                loading = isBusy,
                                onClick = {
                                    onSubmitOrder("MEMBERSHIP", "tier_${plan.tier.lowercase()}", plan.title, "Membership", 0L, plan.amountCents, paymentRefInput.trim())
                                    paymentRefInput = ""
                                },
                                modifier = Modifier.testTag("membership_request_${plan.tier.lowercase()}")
                            )
                        }
                    }
                }
            }

            StoreTab.CREDITS -> {
                item {
                    VyoraGlassCard(borderColor = CyanHighlight.copy(alpha = 0.45f)) {
                        val notice = when (billingStatus) {
                            is BillingAvailability.Ready -> "Credit packs grant atomically after payment confirmation."
                            is BillingAvailability.NotConfigured -> billingStatus.reason
                        }
                        Text(notice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = paymentRefInput,
                            onValueChange = { paymentRefInput = it.take(120) },
                            label = { Text("Optional Payment Reference") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = vyoraTextFieldColors()
                        )
                    }
                }
                items(VyoraCatalog.creditPacks, key = { it.id }) { pack ->
                    VyoraGlassCard(borderColor = CyanHighlight.copy(alpha = 0.4f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(pack.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(pack.priceLabel, style = MaterialTheme.typography.labelLarge, color = VipGold)
                            }
                            if (pack.bonusLabel.isNotBlank()) VyoraBadge(label = pack.bonusLabel, color = EmeraldPulse)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        VyoraPrimaryButton(
                            text = "Request Pack (${pack.priceLabel})",
                            loading = isBusy,
                            onClick = {
                                onSubmitOrder("CREDITS", pack.id, pack.title, "Credits", pack.credits, pack.amountCents, paymentRefInput.trim())
                                paymentRefInput = ""
                            }
                        )
                    }
                }
            }

            StoreTab.INVENTORY -> {
                if (owned.isEmpty()) {
                    item {
                        VyoraEmptyState(
                            title = "Inventory Empty",
                            subtitle = "Claim free items or complete verified orders to grow your collection.",
                            icon = Icons.Rounded.Inventory2
                        )
                    }
                } else {
                    items(owned, key = { it.id }) { item ->
                        VyoraGlassCard(borderColor = if (item.equipped) EmeraldPulse.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(item.category, style = MaterialTheme.typography.bodySmall, color = CyanHighlight)
                                }
                                OutlinedButton(onClick = { onToggleEquipped(item) }) {
                                    Text(if (item.equipped) "Equipped" else "Equip", color = if (item.equipped) EmeraldPulse else CyanHighlight)
                                }
                            }
                        }
                    }
                }
            }

            StoreTab.ORDERS -> {
                if (orders.isEmpty()) {
                    item {
                        VyoraEmptyState(
                            title = "No Orders Yet",
                            subtitle = "Submitted checkout requests and their verification status appear here.",
                            icon = Icons.AutoMirrored.Rounded.ReceiptLong
                        )
                    }
                } else {
                    items(orders, key = { it.id }) { order ->
                        val statusColor = when (order.status) {
                            "FULFILLED" -> EmeraldPulse
                            "REJECTED" -> MaterialTheme.colorScheme.error
                            else -> AmberFlare
                        }
                        VyoraGlassCard(borderColor = statusColor.copy(alpha = 0.5f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(order.itemTitle, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("${order.kind} • ${if (order.amountCents > 0) "$${order.amountCents / 100.0}" else "${order.priceCredits} CR"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                VyoraBadge(label = order.status.replace('_', ' '), color = statusColor)
                            }
                            if (order.paymentRef.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Ref: ${order.paymentRef}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (order.fulfillmentNote.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(order.fulfillmentNote, style = MaterialTheme.typography.bodySmall, color = CyanHighlight)
                            }
                        }
                    }
                }
            }
        }
    }
}
