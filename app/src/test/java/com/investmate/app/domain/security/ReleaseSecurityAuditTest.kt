package com.investmate.app.domain.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseSecurityAuditTest {

    @Test
    fun `clean production configuration returns zero security blockers`() {
        val findings = ReleaseSecurityAudit.auditReleaseConfig(
            apiBaseUrl = "https://api.investmate.in",
            admobAppId = "ca-app-pub-1234567890123456~1111111111",
            bannerUnitId = "ca-app-pub-1234567890123456/2222222222",
            allowBackup = false,
            isMinifyEnabled = true
        )
        assertTrue(findings.isEmpty())
    }

    @Test
    fun `cleartext HTTP api endpoint is flagged as blocker`() {
        val findings = ReleaseSecurityAudit.auditReleaseConfig(
            apiBaseUrl = "http://10.0.2.2:8080",
            admobAppId = "ca-app-pub-1234567890123456~1111111111",
            bannerUnitId = "ca-app-pub-1234567890123456/2222222222",
            allowBackup = false,
            isMinifyEnabled = true
        )
        assertEquals(1, findings.size)
        assertTrue(findings.first().contains("HTTPS"))
    }

    @Test
    fun `Google test AdMob IDs are blocked in production audit`() {
        val findings = ReleaseSecurityAudit.auditReleaseConfig(
            apiBaseUrl = "https://api.investmate.in",
            admobAppId = "ca-app-pub-3940256099942544~3347511713",
            bannerUnitId = "ca-app-pub-3940256099942544/6300978111",
            allowBackup = false,
            isMinifyEnabled = true
        )
        assertEquals(1, findings.size)
        assertTrue(findings.first().contains("AdMob"))
    }

    @Test
    fun `allowBackup true and disabled R8 minification are flagged`() {
        val findings = ReleaseSecurityAudit.auditReleaseConfig(
            apiBaseUrl = "https://api.investmate.in",
            admobAppId = "ca-app-pub-1234567890123456~1111111111",
            bannerUnitId = "ca-app-pub-1234567890123456/2222222222",
            allowBackup = true,
            isMinifyEnabled = false
        )
        assertEquals(2, findings.size)
    }
}