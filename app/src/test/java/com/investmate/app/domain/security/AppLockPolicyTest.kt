package com.investmate.app.domain.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockPolicyTest {

    @Test
    fun `validatePin enforces exactly four numeric digits`() {
        assertNotNull(AppLockPolicy.validatePin("123"))
        assertNotNull(AppLockPolicy.validatePin("12345"))
        assertNotNull(AppLockPolicy.validatePin("12a4"))
        assertNull(AppLockPolicy.validatePin("4829"))
    }

    @Test
    fun `validatePinSetup requires confirmation match`() {
        assertNotNull(AppLockPolicy.validatePinSetup("1234", "4321"))
        assertNull(AppLockPolicy.validatePinSetup("2580", "2580"))
    }

    @Test
    fun `salted SHA-256 hash verifies matching PIN and rejects wrong PIN`() {
        val salt = AppLockPolicy.generateSalt()
        val hash = AppLockPolicy.hashPin("7391", salt)
        assertNotEquals("7391", hash)
        assertTrue(AppLockPolicy.verifyPin("7391", salt, hash))
        assertFalse(AppLockPolicy.verifyPin("0000", salt, hash))
    }

    @Test
    fun `different salts produce distinct hashes for the same PIN`() {
        val h1 = AppLockPolicy.hashPin("1234", "salt_alpha")
        val h2 = AppLockPolicy.hashPin("1234", "salt_beta")
        assertNotEquals(h1, h2)
    }

    @Test
    fun `shouldRelockAfterBackground respects 5 second grace period`() {
        val bgAt = 1_000_000L
        assertFalse(AppLockPolicy.shouldRelockAfterBackground(lockEnabled = false, backgroundedAtMillis = bgAt, nowMillis = bgAt + 10_000L))
        assertFalse(AppLockPolicy.shouldRelockAfterBackground(lockEnabled = true, backgroundedAtMillis = bgAt, nowMillis = bgAt + 3_000L))
        assertTrue(AppLockPolicy.shouldRelockAfterBackground(lockEnabled = true, backgroundedAtMillis = bgAt, nowMillis = bgAt + 5_000L))
    }
}