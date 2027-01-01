package com.investmate.app.domain.monetization

object EntitlementEngine {

    /**
     * Computes authoritative feature access and ad-free eligibility.
     * Rules:
     * 1. Free features remain unlocked forever (even after a paid plan expires).
     * 2. Ad-free access requires BOTH a paid tier AND server verification AND non-expired timestamp.
     * 3. Expiry gracefully reverts to FREE without deleting user financial data.
     */
    fun evaluate(
        tierCode: String,
        billingCycleCode: String,
        status: String,
        adFreeVerifiedByServer: Boolean,
        expiresAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): UserEntitlements {
        val requestedTier = SubscriptionTier.fromCode(tierCode)
        val cycle = BillingCycle.entries.firstOrNull { it.name.equals(billingCycleCode, ignoreCase = true) }
            ?: BillingCycle.NONE

        val isExpired = requestedTier != SubscriptionTier.FREE &&
            (status.equals("EXPIRED", ignoreCase = true) || (expiresAtMillis > 0L && nowMillis > expiresAtMillis))

        val effectiveTier = if (isExpired || !adFreeVerifiedByServer) {
            SubscriptionTier.FREE
        } else {
            requestedTier
        }

        val adFree = effectiveTier != SubscriptionTier.FREE && adFreeVerifiedByServer && !isExpired

        val features = mutableSetOf(
            FeatureFlag.BASIC_FINANCE_TRACKING,
            FeatureFlag.INVESTMENT_NEWS
        )

        if (effectiveTier == SubscriptionTier.PLUS ||
            effectiveTier == SubscriptionTier.FAMILY ||
            effectiveTier == SubscriptionTier.PRO
        ) {
            features.add(FeatureFlag.UNLIMITED_WORKSPACES)
            features.add(FeatureFlag.PDF_EXCEL_CSV_EXPORTS)
            features.add(FeatureFlag.AD_FREE_EXPERIENCE)
        }

        if (effectiveTier == SubscriptionTier.FAMILY || effectiveTier == SubscriptionTier.PRO) {
            features.add(FeatureFlag.FAMILY_WORKSPACE_SHARING)
        }

        if (effectiveTier == SubscriptionTier.PRO) {
            features.add(FeatureFlag.ADVANCED_PORTFOLIO_ANALYTICS)
        }

        return UserEntitlements(
            activeTier = effectiveTier,
            billingCycle = if (effectiveTier == SubscriptionTier.FREE) BillingCycle.NONE else cycle,
            isServerVerified = adFreeVerifiedByServer && !isExpired,
            isExpired = isExpired,
            expiresAtMillis = expiresAtMillis,
            adFree = adFree,
            maxWorkspaces = effectiveTier.maxWorkspaces,
            maxFamilyProfiles = effectiveTier.maxFamilyProfiles,
            unlockedFeatures = features
        )
    }

    fun isIdempotentDuplicate(lastProcessedToken: String?, incomingToken: String): Boolean {
        return !lastProcessedToken.isNullOrBlank() && lastProcessedToken == incomingToken
    }
}
