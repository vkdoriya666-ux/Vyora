package com.example.core

/**
 * Play Store Billing readiness adapter.
 * Keeps checkout flows cleanly decoupled from store SKU provisioning until
 * merchant products are registered in the Play Console. Never simulates real payments
 * or auto-grants unverified digital entitlements client-side.
 */
sealed class BillingAvailability {
    data object Ready : BillingAvailability()
    data class NotConfigured(val reason: String) : BillingAvailability()
}

data class BillingLaunchResult(
    val launched: Boolean,
    val referenceToken: String = "",
    val message: String
)

interface PlayBillingGateway {
    fun availability(): BillingAvailability
    suspend fun launchPurchase(productId: String, isSubscription: Boolean): BillingLaunchResult
}

/**
 * Safe default adapter used before Play Billing SKUs & server-side receipt verification are wired.
 */
class UnconfiguredPlayBillingGateway : PlayBillingGateway {
    override fun availability(): BillingAvailability = BillingAvailability.NotConfigured(
        reason = "Direct in-app checkout activates once store products are linked. Submit an order request with an optional reference below."
    )

    override suspend fun launchPurchase(productId: String, isSubscription: Boolean): BillingLaunchResult =
        BillingLaunchResult(
            launched = false,
            message = "Direct store billing is not linked yet for '$productId'. Submitting a verification order instead."
        )
}
