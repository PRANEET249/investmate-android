package com.investmate.app.domain.ads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterstitialAdPolicyTest {

    @Test
    fun `shouldShowInterstitial returns false when ads are disabled`() {
        assertFalse(
            InterstitialAdPolicy.shouldShowInterstitial(
                adsEnabled = false,
                lastShownAtMillis = 0L,
                nowMillis = 1_000_000L,
                shownCountInSession = 0
            )
        )
    }

    @Test
    fun `shouldShowInterstitial allows first ad and enforces 10 minute cooldown`() {
        val t0 = 1_000_000L
        assertTrue(InterstitialAdPolicy.shouldShowInterstitial(true, 0L, t0, 0))
        assertFalse(InterstitialAdPolicy.shouldShowInterstitial(true, t0, t0 + 5L * 60_000L, 1))
        assertEquals(300L, InterstitialAdPolicy.remainingCooldownSeconds(t0, t0 + 5L * 60_000L))
        assertTrue(InterstitialAdPolicy.shouldShowInterstitial(true, t0, t0 + 10L * 60_000L, 1))
    }

    @Test
    fun `shouldShowInterstitial enforces max session cap`() {
        val t0 = 1_000_000L
        assertFalse(
            InterstitialAdPolicy.shouldShowInterstitial(
                adsEnabled = true,
                lastShownAtMillis = t0,
                nowMillis = t0 + 30L * 60_000L,
                shownCountInSession = InterstitialAdPolicy.MAX_INTERSTITIALS_PER_SESSION
            )
        )
    }

    @Test
    fun `resolveInterstitialUnitId uses Google test ID in debug or test mode`() {
        assertEquals(
            InterstitialAdPolicy.TEST_INTERSTITIAL_UNIT_ID,
            InterstitialAdPolicy.resolveInterstitialUnitId(isDebugBuild = true, testMode = false, configuredUnitId = "ca-app-pub-123/456")
        )
        assertEquals(
            InterstitialAdPolicy.TEST_INTERSTITIAL_UNIT_ID,
            InterstitialAdPolicy.resolveInterstitialUnitId(isDebugBuild = false, testMode = true, configuredUnitId = "ca-app-pub-123/456")
        )
        assertEquals(
            "ca-app-pub-123/456",
            InterstitialAdPolicy.resolveInterstitialUnitId(isDebugBuild = false, testMode = false, configuredUnitId = "ca-app-pub-123/456")
        )
    }

    @Test
    fun `computeAdaptiveBannerWidthDp subtracts padding without exceeding screen width`() {
        assertEquals(328, InterstitialAdPolicy.computeAdaptiveBannerWidthDp(screenWidthPx = 1080, density = 3.0f, horizontalPaddingDp = 32))
        assertEquals(280, InterstitialAdPolicy.computeAdaptiveBannerWidthDp(screenWidthPx = 640, density = 2.0f, horizontalPaddingDp = 80))
    }
}