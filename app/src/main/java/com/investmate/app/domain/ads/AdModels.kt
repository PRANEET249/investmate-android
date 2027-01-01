package com.investmate.app.domain.ads

enum class AdPlacement {
    DASHBOARD_BANNER,
    NEWS_NATIVE,
    EDUCATION_NATIVE,
    CALCULATOR_ACTIVE,     // RESTRICTED: Never show ads
    LOGIN_OR_REGISTER,     // RESTRICTED: Never show ads
    PAYMENT_CONFIRMATION   // RESTRICTED: Never show ads
}

data class AdRuntimeConfig(
    val provider: String = "ADMOB",
    val adsEnabled: Boolean = true,
    val testMode: Boolean = true,
    val bannerUnitId: String = OFFICIAL_TEST_BANNER_UNIT_ID,
    val nativeUnitId: String = OFFICIAL_TEST_NATIVE_UNIT_ID,
    val dashboardBannerEnabled: Boolean = true,
    val newsNativeEnabled: Boolean = true,
    val newsAdFrequency: Int = 3
) {
    companion object {
        const val OFFICIAL_TEST_BANNER_UNIT_ID = "ca-app-pub-8348251373253280/2789996933"
        const val OFFICIAL_TEST_NATIVE_UNIT_ID = "ca-app-pub-8348251373253280/6493438225"
    }
}

data class AdConsentState(
    val personalizedAdsAllowed: Boolean = false,
    val umpStatus: String = "NON_PERSONALIZED_DEFAULT"
)

object AdPlacementPolicy {

    private val restrictedPlacements = setOf(
        AdPlacement.CALCULATOR_ACTIVE,
        AdPlacement.LOGIN_OR_REGISTER,
        AdPlacement.PAYMENT_CONFIRMATION
    )

    fun isPlacementPermitted(
        placement: AdPlacement,
        isAdFreeVerified: Boolean,
        config: AdRuntimeConfig
    ): Boolean {
        if (isAdFreeVerified) return false
        if (!config.adsEnabled) return false
        if (placement in restrictedPlacements) return false

        return when (placement) {
            AdPlacement.DASHBOARD_BANNER -> config.dashboardBannerEnabled
            AdPlacement.NEWS_NATIVE, AdPlacement.EDUCATION_NATIVE -> config.newsNativeEnabled
            else -> false
        }
    }
}
