package com.investmate.app.domain.monetization

enum class SubscriptionTier(
    val displayName: String,
    val displayNameHindi: String,
    val proposedMonthlyInr: Int,
    val proposedYearlyInr: Int,
    val maxWorkspaces: Int,
    val maxFamilyProfiles: Int,
    val adFreeByDefault: Boolean
) {
    FREE("Free Forever", "हमेशा के लिए मुफ्त", 0, 0, 2, 1, false),
    PLUS("Plus", "प्लस प्लान", 99, 799, Int.MAX_VALUE, 1, true),
    FAMILY("Family", "फैमिली प्लान", 199, 1499, Int.MAX_VALUE, 5, true),
    PRO("Pro", "प्रो प्लान", 299, 2499, Int.MAX_VALUE, 5, true);

    companion object {
        fun fromCode(code: String?): SubscriptionTier {
            return entries.firstOrNull { it.name.equals(code, ignoreCase = true) } ?: FREE
        }
    }
}

enum class BillingCycle {
    NONE,
    MONTHLY,
    YEARLY
}

enum class FeatureFlag {
    BASIC_FINANCE_TRACKING,
    INVESTMENT_NEWS,
    UNLIMITED_WORKSPACES,
    PDF_EXCEL_CSV_EXPORTS,
    FAMILY_WORKSPACE_SHARING,
    ADVANCED_PORTFOLIO_ANALYTICS,
    AD_FREE_EXPERIENCE
}

data class UserEntitlements(
    val activeTier: SubscriptionTier,
    val billingCycle: BillingCycle,
    val isServerVerified: Boolean,
    val isExpired: Boolean,
    val expiresAtMillis: Long,
    val adFree: Boolean,
    val maxWorkspaces: Int,
    val maxFamilyProfiles: Int,
    val unlockedFeatures: Set<FeatureFlag>
)