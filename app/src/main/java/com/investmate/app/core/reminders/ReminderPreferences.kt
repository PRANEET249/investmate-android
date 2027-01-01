package com.investmate.app.core.reminders

import android.content.SharedPreferences
import com.investmate.app.domain.reminders.ReminderScheduleCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ReminderSettings(
    val emiEnabled: Boolean,
    val sipEnabled: Boolean,
    val advanceDays: Int,
    val reminderHour: Int
) {
    val anyEnabled: Boolean
        get() = emiEnabled || sipEnabled
}

class ReminderPreferences(
    private val prefs: SharedPreferences
) {
    companion object {
        private const val KEY_EMI_ENABLED = "reminder_emi_enabled"
        private const val KEY_SIP_ENABLED = "reminder_sip_enabled"
        private const val KEY_ADVANCE_DAYS = "reminder_advance_days"
        private const val KEY_REMINDER_HOUR = "reminder_hour_of_day"
        private const val KEY_SENT_ITEM_KEYS = "reminder_sent_item_keys"
        private const val MAX_STORED_SENT_KEYS = 80
    }

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<ReminderSettings> = _settings.asStateFlow()

    fun readSettings(): ReminderSettings {
        return ReminderSettings(
            emiEnabled = prefs.getBoolean(KEY_EMI_ENABLED, false),
            sipEnabled = prefs.getBoolean(KEY_SIP_ENABLED, false),
            advanceDays = prefs.getInt(KEY_ADVANCE_DAYS, ReminderScheduleCalculator.DEFAULT_ADVANCE_DAYS).coerceIn(0, 3),
            reminderHour = prefs.getInt(KEY_REMINDER_HOUR, ReminderScheduleCalculator.DEFAULT_REMINDER_HOUR).coerceIn(0, 23)
        )
    }

    fun setEmiEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_EMI_ENABLED, enabled).apply()
        _settings.value = readSettings()
    }

    fun setSipEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SIP_ENABLED, enabled).apply()
        _settings.value = readSettings()
    }

    fun setAdvanceDays(days: Int) {
        prefs.edit().putInt(KEY_ADVANCE_DAYS, days.coerceIn(0, 3)).apply()
        _settings.value = readSettings()
    }

    fun setReminderHour(hour: Int) {
        prefs.edit().putInt(KEY_REMINDER_HOUR, hour.coerceIn(0, 23)).apply()
        _settings.value = readSettings()
    }

    fun getSentItemKeys(): Set<String> {
        return prefs.getStringSet(KEY_SENT_ITEM_KEYS, emptySet())?.toSet() ?: emptySet()
    }

    fun markItemsNotified(newKeys: Collection<String>) {
        if (newKeys.isEmpty()) return
        val combined = LinkedHashSet<String>(getSentItemKeys())
        combined.addAll(newKeys)
        val trimmed = if (combined.size > MAX_STORED_SENT_KEYS) {
            combined.toList().takeLast(MAX_STORED_SENT_KEYS).toSet()
        } else {
            combined
        }
        prefs.edit().putStringSet(KEY_SENT_ITEM_KEYS, trimmed).apply()
    }
}