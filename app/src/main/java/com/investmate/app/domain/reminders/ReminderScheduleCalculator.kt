package com.investmate.app.domain.reminders

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class ReminderCopy(
    val title: String,
    val body: String
)

data class DueMatch(
    val billingMonthKey: String,
    val dueDay: Int,
    val daysUntilDue: Int
)

data class DueCountdown(
    val daysRemaining: Int,
    val nextDueYear: Int,
    val nextDueMonthOneBased: Int,
    val nextDueDay: Int,
    val nextDueDateLabel: String,
    val billingMonthKey: String
)

data class ScheduledEmiItem(
    val id: String,
    val name: String,
    val monthlyEmi: Double,
    val dueDay: Int,
    val daysUntilDue: Int,
    val billingMonthKey: String
)

data class ScheduledSipItem(
    val id: String,
    val name: String,
    val monthlySipAmount: Double,
    val dueDay: Int,
    val daysUntilDue: Int,
    val billingMonthKey: String,
    val frequency: String = "MONTHLY"
)

object ReminderScheduleCalculator {

    const val DEFAULT_REMINDER_HOUR = 9
    const val DEFAULT_ADVANCE_DAYS = 1

    fun frequencyStepMonths(frequency: String): Int = when (frequency.uppercase(Locale.US)) {
        "QUARTERLY" -> 3
        "HALF_YEARLY" -> 6
        "ANNUALLY" -> 12
        else -> 1
    }

    fun frequencyDisplayLabel(frequency: String): String = when (frequency.uppercase(Locale.US)) {
        "QUARTERLY" -> "Quarterly"
        "HALF_YEARLY" -> "Half-Yearly"
        "ANNUALLY" -> "Annual"
        else -> "Monthly"
    }

    fun clampDayOfMonth(configuredDay: Int, maxDayInMonth: Int): Int {
        val safeMax = maxDayInMonth.coerceIn(28, 31)
        return configuredDay.coerceIn(1, safeMax)
    }

    fun formatMonthKey(year: Int, monthOneBased: Int): String {
        return String.format(Locale.US, "%04d-%02d", year, monthOneBased.coerceIn(1, 12))
    }

    fun buildItemNotificationKey(typePrefix: String, itemId: String, billingMonthKey: String): String {
        return "${typePrefix}_${itemId}_${billingMonthKey}"
    }

    /**
     * Computes exact calendar days remaining (0 = Due Today) to the next scheduled EMI or SIP date,
     * supporting Monthly, Quarterly, Half-Yearly, and Annual frequencies.
     */
    fun calculateNextDueCountdown(
        todayYear: Int,
        todayMonthOneBased: Int,
        todayDay: Int,
        configuredDueDay: Int,
        frequency: String = "MONTHLY",
        startMonthOneBased: Int = 1
    ): DueCountdown? {
        if (configuredDueDay !in 1..31) return null
        val step = frequencyStepMonths(frequency)
        val anchorMonthIndex = (startMonthOneBased.coerceIn(1, 12) - 1)

        val todayCal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, todayYear)
            set(Calendar.MONTH, (todayMonthOneBased - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, todayDay.coerceIn(1, 31))
        }

        val labelFmt = SimpleDateFormat("dd MMM", Locale.US)

        for (monthOffset in 0..14) {
            val candidate = (todayCal.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, monthOffset)
            }
            val candMonthIdx = candidate.get(Calendar.MONTH)
            val aligned = if (step == 1) true else ((candMonthIdx - anchorMonthIndex) % step + step) % step == 0
            if (!aligned) continue

            val maxDay = candidate.getActualMaximum(Calendar.DAY_OF_MONTH)
            val effectiveDay = clampDayOfMonth(configuredDueDay, maxDay)
            candidate.set(Calendar.DAY_OF_MONTH, effectiveDay)

            val diffMillis = candidate.timeInMillis - todayCal.timeInMillis
            if (diffMillis < 0L) continue

            val daysRemaining = ((diffMillis + 43_200_000L) / 86_400_000L).toInt().coerceAtLeast(0)
            val dueYear = candidate.get(Calendar.YEAR)
            val dueMonth = candidate.get(Calendar.MONTH) + 1

            return DueCountdown(
                daysRemaining = daysRemaining,
                nextDueYear = dueYear,
                nextDueMonthOneBased = dueMonth,
                nextDueDay = effectiveDay,
                nextDueDateLabel = labelFmt.format(candidate.time),
                billingMonthKey = formatMonthKey(dueYear, dueMonth)
            )
        }
        return null
    }

    fun calculateNextDueCountdownToday(
        configuredDueDay: Int,
        frequency: String = "MONTHLY",
        startMonthOneBased: Int = 1
    ): DueCountdown? {
        val now = Calendar.getInstance()
        return calculateNextDueCountdown(
            todayYear = now.get(Calendar.YEAR),
            todayMonthOneBased = now.get(Calendar.MONTH) + 1,
            todayDay = now.get(Calendar.DAY_OF_MONTH),
            configuredDueDay = configuredDueDay,
            frequency = frequency,
            startMonthOneBased = startMonthOneBased
        )
    }

    fun findUpcomingDueMatch(
        todayYear: Int,
        todayMonthOneBased: Int,
        todayDay: Int,
        configuredDueDay: Int,
        advanceDays: Int,
        frequency: String = "MONTHLY",
        startMonthOneBased: Int = 1
    ): DueMatch? {
        val safeAdvance = advanceDays.coerceIn(0, 3)
        val countdown = calculateNextDueCountdown(
            todayYear = todayYear,
            todayMonthOneBased = todayMonthOneBased,
            todayDay = todayDay,
            configuredDueDay = configuredDueDay,
            frequency = frequency,
            startMonthOneBased = startMonthOneBased
        ) ?: return null

        return if (countdown.daysRemaining <= safeAdvance) {
            DueMatch(
                billingMonthKey = countdown.billingMonthKey,
                dueDay = countdown.nextDueDay,
                daysUntilDue = countdown.daysRemaining
            )
        } else {
            null
        }
    }

    fun computeInitialDelayMillis(
        nowMillis: Long,
        targetHour: Int,
        targetMinute: Int = 0
    ): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, targetHour.coerceIn(0, 23))
            set(Calendar.MINUTE, targetMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return (cal.timeInMillis - nowMillis).coerceAtLeast(60_000L)
    }

    private fun formatDueTiming(daysUntilDue: Int, isHindi: Boolean): String {
        return if (isHindi) {
            when (daysUntilDue) {
                0 -> "आज देय"
                1 -> "कल देय"
                else -> "$daysUntilDue दिन में"
            }
        } else {
            when (daysUntilDue) {
                0 -> "Due Today"
                1 -> "Due Tomorrow"
                else -> "In $daysUntilDue Days"
            }
        }
    }

    fun buildGroupedEmiCopy(
        items: List<ScheduledEmiItem>,
        isHindi: Boolean
    ): ReminderCopy? {
        if (items.isEmpty()) return null
        if (items.size == 1) {
            val item = items.first()
            val timing = formatDueTiming(item.daysUntilDue, isHindi)
            val emiStr = String.format(Locale.US, "%,.0f", item.monthlyEmi)
            return if (isHindi) {
                ReminderCopy(
                    title = "EMI रिमाइंडर: ${item.name} ($timing)",
                    body = "₹$emiStr की EMI तारीख ${item.dueDay} को देय है। बैंक बैलेंस तैयार रखें और InvestMate में भुगतान दर्ज करें।"
                )
            } else {
                ReminderCopy(
                    title = "EMI Reminder: ${item.name} ($timing)",
                    body = "₹$emiStr due on Day ${item.dueDay}. Keep bank balance ready & open InvestMate to log your Principal/Interest split."
                )
            }
        }

        val totalEmi = String.format(Locale.US, "%,.0f", items.sumOf { it.monthlyEmi })
        val summaryLines = items.take(3).joinToString("\n") { item ->
            val amt = String.format(Locale.US, "%,.0f", item.monthlyEmi)
            "• ${item.name}: ₹$amt (Day ${item.dueDay})"
        }
        val extra = if (items.size > 3) "\n+${items.size - 3} more" else ""
        return if (isHindi) {
            ReminderCopy(
                title = "${items.size} आगामी EMI — ₹$totalEmi",
                body = "$summaryLines$extra\nभुगतान दर्ज करने के लिए InvestMate खोलें।"
            )
        } else {
            ReminderCopy(
                title = "${items.size} Upcoming EMIs — ₹$totalEmi",
                body = "$summaryLines$extra\nOpen InvestMate to keep balance ready & record EMI splits."
            )
        }
    }

    fun buildGroupedSipCopy(
        items: List<ScheduledSipItem>,
        isHindi: Boolean
    ): ReminderCopy? {
        if (items.isEmpty()) return null
        if (items.size == 1) {
            val item = items.first()
            val timing = formatDueTiming(item.daysUntilDue, isHindi)
            val freqLabel = frequencyDisplayLabel(item.frequency)
            val amtLabel = if (item.monthlySipAmount > 0.0) {
                "₹${String.format(Locale.US, "%,.0f", item.monthlySipAmount)} "
            } else ""
            return if (isHindi) {
                ReminderCopy(
                    title = "SIP रिमाइंडर: ${item.name} ($timing)",
                    body = "${amtLabel}$freqLabel SIP तारीख ${item.dueDay} को देय है। बैंक बैलेंस जांचें और पोर्टफोलियो अपडेट करें।"
                )
            } else {
                ReminderCopy(
                    title = "SIP Reminder: ${item.name} ($timing)",
                    body = "${amtLabel}$freqLabel SIP due on Day ${item.dueDay}. Keep balance ready & update your holding in InvestMate."
                )
            }
        }

        val totalSip = items.sumOf { it.monthlySipAmount }
        val totalTag = if (totalSip > 0.0) " — ₹${String.format(Locale.US, "%,.0f", totalSip)}" else ""
        val summaryLines = items.take(3).joinToString("\n") { item ->
            val amt = if (item.monthlySipAmount > 0.0) ": ₹${String.format(Locale.US, "%,.0f", item.monthlySipAmount)}" else ""
            "• ${item.name}$amt (${frequencyDisplayLabel(item.frequency)}, Day ${item.dueDay})"
        }
        val extra = if (items.size > 3) "\n+${items.size - 3} more" else ""
        return if (isHindi) {
            ReminderCopy(
                title = "${items.size} आगामी SIP$totalTag",
                body = "$summaryLines$extra\nInvestMate में अपना SIP और NAV अपडेट करें।"
            )
        } else {
            ReminderCopy(
                title = "${items.size} Upcoming SIPs$totalTag",
                body = "$summaryLines$extra\nOpen InvestMate to keep balance ready & update your portfolio."
            )
        }
    }

    fun buildTestReminderCopy(
        scheduledLoanCount: Int,
        scheduledSipCount: Int,
        advanceDays: Int,
        isHindi: Boolean
    ): ReminderCopy {
        val leadText = if (advanceDays == 0) "when countdown hits 0" else "$advanceDays day(s) before & when countdown hits 0"
        return if (isHindi) {
            ReminderCopy(
                title = "InvestMate EMI और SIP रिमाइंडर सक्रिय है",
                body = "$scheduledLoanCount ऋण EMI और $scheduledSipCount SIP तारीखें सेट हैं। काउंटडाउन 0 होने पर सूचना अपने आप आएगी।"
            )
        } else {
            if (scheduledLoanCount + scheduledSipCount > 0) {
                ReminderCopy(
                    title = "InvestMate Reminders Active",
                    body = "Tracking $scheduledLoanCount loan EMI date(s) & $scheduledSipCount SIP schedule(s). Alerts drop $leadText."
                )
            } else {
                ReminderCopy(
                    title = "InvestMate Reminders Active",
                    body = "Notifications are working! Edit any Loan or Investment in the Investments tab to set its EMI or SIP due date."
                )
            }
        }
    }
}