package com.investmate.app.core.security

import android.content.SharedPreferences
import com.investmate.app.domain.security.AppLockPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppLockManager(
    private val prefs: SharedPreferences
) {
    companion object {
        private const val KEY_LOCK_ENABLED = "app_lock_enabled"
        private const val KEY_BIOMETRIC_ENABLED = "app_lock_biometric"
        private const val KEY_PIN_HASH = "app_lock_pin_hash"
        private const val KEY_PIN_SALT = "app_lock_pin_salt"
    }

    private val _isLockEnabled = MutableStateFlow(readLockEnabled())
    val isLockEnabled: StateFlow<Boolean> = _isLockEnabled.asStateFlow()

    private val _isBiometricEnabled = MutableStateFlow(prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false))
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    private val _isLocked = MutableStateFlow(readLockEnabled())
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private var backgroundedAtMillis: Long = 0L

    @Volatile
    private var suppressNextRelock: Boolean = false

    private fun readLockEnabled(): Boolean {
        val enabled = prefs.getBoolean(KEY_LOCK_ENABLED, false)
        val hasHash = !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()
        return enabled && hasHash
    }

    fun suppressNextRelockOnce() {
        suppressNextRelock = true
    }

    fun enablePinLock(pin: String, enableBiometric: Boolean = false) {
        val salt = AppLockPolicy.generateSalt()
        val hash = AppLockPolicy.hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash)
            .putBoolean(KEY_LOCK_ENABLED, true)
            .putBoolean(KEY_BIOMETRIC_ENABLED, enableBiometric)
            .apply()
        _isLockEnabled.value = true
        _isBiometricEnabled.value = enableBiometric
        _isLocked.value = false
        backgroundedAtMillis = 0L
    }

    fun changePin(newPin: String) {
        val salt = AppLockPolicy.generateSalt()
        val hash = AppLockPolicy.hashPin(newPin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash)
            .apply()
    }

    fun disablePinLock() {
        prefs.edit()
            .putBoolean(KEY_LOCK_ENABLED, false)
            .putBoolean(KEY_BIOMETRIC_ENABLED, false)
            .remove(KEY_PIN_HASH)
            .remove(KEY_PIN_SALT)
            .apply()
        _isLockEnabled.value = false
        _isBiometricEnabled.value = false
        _isLocked.value = false
        backgroundedAtMillis = 0L
    }

    fun setBiometricEnabled(enabled: Boolean) {
        val effective = enabled && _isLockEnabled.value
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, effective).apply()
        _isBiometricEnabled.value = effective
    }

    fun verifyPin(inputPin: String): Boolean {
        val salt = prefs.getString(KEY_PIN_SALT, "") ?: ""
        val hash = prefs.getString(KEY_PIN_HASH, "") ?: ""
        return AppLockPolicy.verifyPin(inputPin, salt, hash)
    }

    fun verifyAndUnlock(inputPin: String): Boolean {
        val ok = verifyPin(inputPin)
        if (ok) {
            _isLocked.value = false
            backgroundedAtMillis = 0L
        }
        return ok
    }

    fun unlockViaBiometric() {
        _isLocked.value = false
        backgroundedAtMillis = 0L
    }

    fun lockNow() {
        if (_isLockEnabled.value) {
            _isLocked.value = true
            backgroundedAtMillis = 0L
        }
    }

    fun onAppBackgrounded() {
        if (_isLockEnabled.value && !_isLocked.value) {
            backgroundedAtMillis = System.currentTimeMillis()
        }
    }

    fun onAppForegrounded() {
        if (suppressNextRelock) {
            suppressNextRelock = false
            backgroundedAtMillis = 0L
            return
        }
        if (
            AppLockPolicy.shouldRelockAfterBackground(
                lockEnabled = _isLockEnabled.value,
                backgroundedAtMillis = backgroundedAtMillis,
                nowMillis = System.currentTimeMillis()
            )
        ) {
            _isLocked.value = true
        }
        backgroundedAtMillis = 0L
    }
}