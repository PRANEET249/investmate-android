package com.investmate.app.core.reminders

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.investmate.app.domain.reminders.ReminderScheduleCalculator
import java.util.concurrent.TimeUnit

class ReminderScheduler(
    private val reminderPreferences: ReminderPreferences
) {
    companion object {
        const val UNIQUE_DAILY_WORK_NAME = "investmate_daily_emi_sip_reminder"
    }

    fun syncSchedule(context: Context) {
        val settings = reminderPreferences.readSettings()
        val workManager = WorkManager.getInstance(context.applicationContext)

        if (!settings.anyEnabled) {
            workManager.cancelUniqueWork(UNIQUE_DAILY_WORK_NAME)
            return
        }

        ReminderNotificationHelper.ensureChannel(context.applicationContext)

        val initialDelayMs = ReminderScheduleCalculator.computeInitialDelayMillis(
            nowMillis = System.currentTimeMillis(),
            targetHour = settings.reminderHour
        )

        val dailyRequest = PeriodicWorkRequestBuilder<MonthlyReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
            .addTag(UNIQUE_DAILY_WORK_NAME)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_DAILY_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            dailyRequest
        )
    }

    fun sendTestNotificationNow(context: Context) {
        ReminderNotificationHelper.ensureChannel(context.applicationContext)
        val testRequest = OneTimeWorkRequestBuilder<MonthlyReminderWorker>()
            .setInputData(workDataOf(MonthlyReminderWorker.KEY_FORCE_TEST to true))
            .build()
        WorkManager.getInstance(context.applicationContext).enqueue(testRequest)
    }
}