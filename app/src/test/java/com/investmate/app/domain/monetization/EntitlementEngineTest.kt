package com.investmate.app.domain.monetization

import com.investmate.app.domain.ads.AdPlacement
import com.investmate.app.domain.ads.AdPlacementPolicy
import com.investmate.app.domain.ads.AdRuntimeConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EntitlementEngineTest {

    @Test
    fun `verified PLUS subscription grants ad-free access and unlimited workspaces`() {
        val futureExpiry = System.currentTimeMillis() + 86_400_000L
        val ent = EntitlementEngine.evaluate(
            tierCode = "PLUS",
            billingCycleCode = "YEARLY",
            status = "ACTIVE",
            adFreeVerifiedByServer = true,
            expiresAtMillis = futureExpiry
        )
        assertEquals(SubscriptionTier.PLUS, ent.activeTier)
        assertTrue(ent.adFree)
        assertTrue(FeatureFlag.UNLIMITED_WORKSPACES in ent.unlockedFeatures)
        assertFalse(AdPlacementPolicy.isPlacementPermitted(AdPlacement.DASHBOARD_BANNER, ent.adFree, AdRuntimeConfig()))
    }

    @Test
    fun `unverified client-only PLUS claim cannot disable ads`() {
        val ent = EntitlementEngine.evaluate(
            tierCode = "PLUS",
            billingCycleCode = "MONTHLY",
            status = "ACTIVE",
            adFreeVerifiedByServer = false,
            expiresAtMillis = System.currentTimeMillis() + 86_400_000L
        )
        assertEquals(SubscriptionTier.FREE, ent.activeTier)
        assertFalse(ent.adFree)
    }

    @Test
    fun `expired subscription reverts to FREE while retaining core free access`() {
        val pastExpiry = System.currentTimeMillis() - 10_000L
        val ent = EntitlementEngine.evaluate(
            tierCode = "FAMILY",
            billingCycleCode = "MONTHLY",
            status = "ACTIVE",
            adFreeVerifiedByServer = true,
            expiresAtMillis = pastExpiry
        )
        assertEquals(SubscriptionTier.FREE, ent.activeTier)
        assertTrue(ent.isExpired)
        assertFalse(ent.adFree)
        assertTrue(FeatureFlag.BASIC_FINANCE_TRACKING in ent.unlockedFeatures)
        assertTrue(FeatureFlag.INVESTMENT_NEWS in ent.unlockedFeatures)
    }

    @Test
    fun `ad policy strictly blocks ads on calculators, login, and payment screens even for FREE users`() {
        val config = AdRuntimeConfig(adsEnabled = true, dashboardBannerEnabled = true, newsNativeEnabled = true)
        assertFalse(AdPlacementPolicy.isPlacementPermitted(AdPlacement.CALCULATOR_ACTIVE, false, config))
        assertFalse(AdPlacementPolicy.isPlacementPermitted(AdPlacement.LOGIN_OR_REGISTER, false, config))
        assertFalse(AdPlacementPolicy.isPlacementPermitted(AdPlacement.PAYMENT_CONFIRMATION, false, config))
        assertTrue(AdPlacementPolicy.isPlacementPermitted(AdPlacement.DASHBOARD_BANNER, false, config))
        assertTrue(AdPlacementPolicy.isPlacementPermitted(AdPlacement.NEWS_NATIVE, false, config))
    }
}
