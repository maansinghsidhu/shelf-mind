package io.appfactory.shelfmind.platform

import kotlinx.coroutines.flow.StateFlow

enum class AppTier {
    FREE,
    PRO,
}

enum class EntitlementSource {
    DEFAULT_FREE,
    LOCAL_PREVIEW_UNLOCK,
    PLAY_BILLING,
}

enum class BillingPlan(
    val title: String,
    val priceLabel: String,
    val badge: String?,
    val subtitle: String,
) {
    MONTHLY(
        title = "Monthly",
        priceLabel = "$2.99 / mo",
        badge = null,
        subtitle = "Flexible month-to-month access",
    ),
    YEARLY(
        title = "Yearly",
        priceLabel = "$19.99 / yr",
        badge = "Save 44%",
        subtitle = "Just $1.67 / month billed annually",
    ),
    LIFETIME(
        title = "Lifetime",
        priceLabel = "$39.99 once",
        badge = "One-time",
        subtitle = "Pay once, keep ShelfMind Pro forever",
    ),
}

/**
 * Single source of truth for Free vs Pro entitlements across the app.
 * UI & ViewModels read [tier] only, allowing full Free/Pro testing before
 * Google Play Billing is connected in `src/play/`.
 */
interface EntitlementRepository {
    val tier: StateFlow<AppTier>
    val source: StateFlow<EntitlementSource>
    val isBillingLive: Boolean

    suspend fun setPreviewTier(tier: AppTier)

    suspend fun refreshEntitlements()

    suspend fun restorePurchases(): Result<AppTier>
}
