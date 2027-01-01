package com.investmate.app.core.preferences

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppLanguageManager(
    private val prefs: SharedPreferences
) {
    companion object {
        private const val KEY_IS_HINDI = "app_language_hindi"
    }

    private val _isHindi = MutableStateFlow(prefs.getBoolean(KEY_IS_HINDI, false))
    val isHindi: StateFlow<Boolean> = _isHindi.asStateFlow()

    fun toggle() {
        setHindi(!_isHindi.value)
    }

    fun setHindi(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_IS_HINDI, enabled).apply()
        _isHindi.value = enabled
    }
}