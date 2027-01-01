package com.investmate.app.domain.security

object ReleaseSecurityAudit {

    private const val GOOGLE_TEST_PUB_PREFIX = "ca-app-pub-3940256099942544"

    fun isHttpsEndpoint(url: String): Boolean {
        return url.trim().startsWith("https://", ignoreCase = true)
    }

    fun isTestAdMobId(id: String): Boolean {
        return id.trim().startsWith(GOOGLE_TEST_PUB_PREFIX, ignoreCase = true)
    }

    fun auditReleaseConfig(
        apiBaseUrl: String,
        admobAppId: String,
        bannerUnitId: String,
        allowBackup: Boolean,
        isMinifyEnabled: Boolean
    ): List<String> {
        val findings = mutableListOf<String>()
        if (!isHttpsEndpoint(apiBaseUrl)) {
            findings.add("BLOCKER: Production API_BASE_URL must enforce HTTPS.")
        }
        if (isTestAdMobId(admobAppId) || isTestAdMobId(bannerUnitId)) {
            findings.add("BLOCKER: Replace Google Test AdMob IDs with live AdMob IDs before Play Store upload.")
        }
        if (allowBackup) {
            findings.add("BLOCKER: android:allowBackup must be false for personal financial databases.")
        }
        if (!isMinifyEnabled) {
            findings.add("BLOCKER: R8 code shrinking (isMinifyEnabled) must be true for release builds.")
        }
        return findings
    }
}