package com.investmate.app.core.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.investmate.app.data.local.InvestMateDatabase
import com.investmate.app.domain.reminders.ReminderScheduleCalculator
import com.investmate.app.domain.reminders.ScheduledEmiItem
import com.investmate.app.domain.reminders.ScheduledSipItem
import java.util.Calendar

class MonthlyReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val KEY_FORCE_TEST = "force_test_notification"
    }

    override suspend fun doWork(): Result {
        val context = applicationContext
        if (!ReminderNotificationHelper.hasNotificationPermission(context)) {
            return Result.success()
        }

        val prefs = context.getSharedPreferences("investmate_settings", Context.MODE_PRIVATE)
        val reminderPrefs = ReminderPreferences(prefs)
        val settings = reminderPrefs.readSettings()
        val isHindi = prefs.getBoolean("app_language_hindi", false)
        val isForceTest = inputData.getBoolean(KEY_FORCE_TEST, false)

        val dao = InvestMateDatabase.getDatabase(context).reminderDao()
        val activeLoans = dao.getActiveLoans()
        val investments = dao.getAllInvestments()

        if (isForceTest) {
            val scheduledLoans = activeLoans.filter { it.emiDueDay in 1..28 }
            val scheduledSips = investments.filter { it.sipDueDay in 1..28 }
            val copy = ReminderScheduleCalculator.buildTestReminderCopy(
                scheduledLoanCount = scheduledLoans.size,
                scheduledSipCount = scheduledSips.size,
                advanceDays = settings.advanceDays,
                isHindi = isHindi
            )
            ReminderNotificationHelper.showReminder(
                context = context,
                notificationId = ReminderNotificationHelper.NOTIFICATION_ID_EMI,
                title = copy.title,
                body = copy.body,
                reminderType = "TEST"
            )
            return Result.success()
        }

        if (!settings.anyEnabled) {
            return Result.success()
        }

        val cal = Calendar.getInstance()
        val todayYear = cal.get(Calendar.YEAR)
        val todayMonthOneBased = cal.get(Calendar.MONTH) + 1
        val todayDay = cal.get(Calendar.DAY_OF_MONTH)
        val sentKeys = reminderPrefs.getSentItemKeys()

        if (settings.emiEnabled) {
            val dueEmis = ArrayList<ScheduledEmiItem>()
            val newKeys = ArrayList<String>()

            for (loan in activeLoans) {
                if (loan.emiDueDay !in 1..28) continue
                val match = ReminderScheduleCalculator.findUpcomingDueMatch(
                    todayYear = todayYear,
                    todayMonthOneBased = todayMonthOneBased,
                    todayDay = todayDay,
                    configuredDueDay = loan.emiDueDay,
                    advanceDays = settings.advanceDays
                ) ?: continue

                // Separate dedup keys so reaching countdown = 0 ALWAYS drops a Due-Today alert
                val stagePrefix = if (match.daysUntilDue == 0) "EMI_DUE0" else "EMI_ADV"
                val key = ReminderScheduleCalculator.buildItemNotificationKey(stagePrefix, loan.liabilityId, match.billingMonthKey)
                if (key !in sentKeys) {
                    dueEmis.add(
                        ScheduledEmiItem(
                            id = loan.liabilityId,
                            name = loan.name,
                            monthlyEmi = loan.monthlyEmi,
                            dueDay = match.dueDay,
                            daysUntilDue = match.daysUntilDue,
                            billingMonthKey = match.billingMonthKey
                        )
                    )
                    newKeys.add(key)
                }
            }

            val copy = ReminderScheduleCalculator.buildGroupedEmiCopy(dueEmis, isHindi)
            if (copy != null) {
                val posted = ReminderNotificationHelper.showReminder(
                    context = context,
                    notificationId = ReminderNotificationHelper.NOTIFICATION_ID_EMI,
                    title = copy.title,
                    body = copy.body,
                    reminderType = "EMI"
                )
                if (posted) reminderPrefs.markItemsNotified(newKeys)
            }
        }

        if (settings.sipEnabled) {
            val dueSips = ArrayList<ScheduledSipItem>()
            val newKeys = ArrayList<String>()

            for (inv in investments) {
                if (inv.sipDueDay !in 1..28) continue
                val match = ReminderScheduleCalculator.findUpcomingDueMatch(
                    todayYear = todayYear,
                    todayMonthOneBased = todayMonthOneBased,
                    todayDay = todayDay,
                    configuredDueDay = inv.sipDueDay,
                    advanceDays = settings.advanceDays,
                    frequency = inv.sipFrequency,
                    startMonthOneBased = inv.sipStartMonth
                ) ?: continue

                val stagePrefix = if (match.daysUntilDue == 0) "SIP_DUE0" else "SIP_ADV"
                val key = ReminderScheduleCalculator.buildItemNotificationKey(stagePrefix, inv.investmentId, match.billingMonthKey)
                if (key !in sentKeys) {
                    dueSips.add(
                        ScheduledSipItem(
                            id = inv.investmentId,
                            name = inv.name,
                            monthlySipAmount = inv.monthlySipAmount,
                            dueDay = match.dueDay,
                            daysUntilDue = match.daysUntilDue,
                            billingMonthKey = match.billingMonthKey,
                            frequency = inv.sipFrequency
                        )
                    )
                    newKeys.add(key)
                }
            }

            val copy = ReminderScheduleCalculator.buildGroupedSipCopy(dueSips, isHindi)
            if (copy != null) {
                val posted = ReminderNotificationHelper.showReminder(
                    context = context,
                    notificationId = ReminderNotificationHelper.NOTIFICATION_ID_SIP,
                    title = copy.title,
                    body = copy.body,
                    reminderType = "SIP"
                )
                if (posted) reminderPrefs.markItemsNotified(newKeys)
            }
        }

        return Result.success()
    }
}