package com.investmate.app.domain.ads

object InterstitialAdPolicy {

    const val DEFAULT_COOLDOWN_MILLIS = 10L * 60L * 1000L
    const val MAX_INTERSTITIALS_PER_SESSION = 3
    const val TEST_INTERSTITIAL_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"

    // Replace with your live AdMob Interstitial Ad Unit ID before public Play Store launch
    const val RELEASE_INTERSTITIAL_UNIT_ID = "ca-app-pub-8348251373253280/9357219375"

    fun shouldShowInterstitial(
        adsEnabled: Boolean,
        lastShownAtMillis: Long,
        nowMillis: Long,
        shownCountInSession: Int,
        cooldownMillis: Long = DEFAULT_COOLDOWN_MILLIS,
        maxPerSession: Int = MAX_INTERSTITIALS_PER_SESSION
    ): Boolean {
        if (!adsEnabled) return false
        if (shownCountInSession >= maxPerSession) return false
        if (lastShownAtMillis > 0L && (nowMillis - lastShownAtMillis) < cooldownMillis) return false
        return true
    }

    fun remainingCooldownSeconds(
        lastShownAtMillis: Long,
        nowMillis: Long,
        cooldownMillis: Long = DEFAULT_COOLDOWN_MILLIS
    ): Long {
        if (lastShownAtMillis <= 0L) return 0L
        val remainingMillis = cooldownMillis - (nowMillis - lastShownAtMillis)
        return (remainingMillis / 1000L).coerceAtLeast(0L)
    }

    fun resolveInterstitialUnitId(
        isDebugBuild: Boolean,
        testMode: Boolean,
        configuredUnitId: String = RELEASE_INTERSTITIAL_UNIT_ID
    ): String {
        val cleaned = configuredUnitId.trim()
        return if (isDebugBuild || testMode || cleaned.isEmpty()) {
            TEST_INTERSTITIAL_UNIT_ID
        } else {
            cleaned
        }
    }

    fun computeAdaptiveBannerWidthDp(
        screenWidthPx: Int,
        density: Float,
        horizontalPaddingDp: Int = 32
    ): Int {
        val screenWidthDp = if (density > 0f) (screenWidthPx / density).toInt() else 360
        val target = screenWidthDp - horizontalPaddingDp
        return target.coerceIn(280, screenWidthDp.coerceAtLeast(280))
    }
}