package com.investmate.app.domain.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminAccessPolicyTest {

    @Test
    fun `release builds hide admin controls for regular users`() {
        assertFalse(
            AdminAccessPolicy.canAccessAdminTools(
                isDebugBuild = false,
                userEmail = "rohan@investmate.in",
                developerUnlockEnabled = false
            )
        )
    }

    @Test
    fun `debug builds, authorized emails, and developer unlock grant admin access`() {
        assertTrue(AdminAccessPolicy.canAccessAdminTools(isDebugBuild = true, userEmail = "user@gmail.com"))
        assertTrue(AdminAccessPolicy.canAccessAdminTools(isDebugBuild = false, userEmail = "admin@investmate.in"))
        assertTrue(AdminAccessPolicy.canAccessAdminTools(isDebugBuild = false, userEmail = "user@gmail.com", developerUnlockEnabled = true))
    }
}