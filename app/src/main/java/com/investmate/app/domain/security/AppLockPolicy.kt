package com.investmate.app.domain.security

import java.security.MessageDigest
import java.security.SecureRandom

object AppLockPolicy {

    const val PIN_LENGTH = 4
    const val DEFAULT_GRACE_PERIOD_MILLIS = 5_000L

    fun validatePin(pin: String): String? {
        return when {
            pin.length != PIN_LENGTH -> "PIN must be exactly $PIN_LENGTH digits."
            !pin.all { it.isDigit() } -> "PIN must contain digits (0-9) only."
            else -> null
        }
    }

    fun validatePinSetup(pin: String, confirmPin: String): String? {
        val baseError = validatePin(pin)
        if (baseError != null) return baseError
        if (pin != confirmPin) return "PINs do not match."
        return null
    }

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$pin:investmate_vault_v1".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(inputPin: String, salt: String, storedHash: String): Boolean {
        if (salt.isBlank() || storedHash.isBlank()) return false
        if (validatePin(inputPin) != null) return false
        return MessageDigest.isEqual(
            hashPin(inputPin, salt).toByteArray(Charsets.UTF_8),
            storedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun shouldRelockAfterBackground(
        lockEnabled: Boolean,
        backgroundedAtMillis: Long,
        nowMillis: Long,
        gracePeriodMillis: Long = DEFAULT_GRACE_PERIOD_MILLIS
    ): Boolean {
        if (!lockEnabled || backgroundedAtMillis <= 0L) return false
        val elapsed = nowMillis - backgroundedAtMillis
        return elapsed >= gracePeriodMillis
    }
}