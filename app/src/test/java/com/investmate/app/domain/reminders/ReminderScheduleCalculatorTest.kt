package com.investmate.app.domain.reminders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ReminderScheduleCalculatorTest {

    @Test
    fun `findUpcomingDueMatch matches same-month due date within advance window`() {
        assertNull(ReminderScheduleCalculator.findUpcomingDueMatch(2026, 12, 3, configuredDueDay = 5, advanceDays = 1))
        val dayBefore = ReminderScheduleCalculator.findUpcomingDueMatch(2026, 12, 4, configuredDueDay = 5, advanceDays = 1)
        assertNotNull(dayBefore)
        assertEquals("2026-12", dayBefore!!.billingMonthKey)
        assertEquals(1, dayBefore.daysUntilDue)

        val onDueDay = ReminderScheduleCalculator.findUpcomingDueMatch(2026, 12, 5, configuredDueDay = 5, advanceDays = 1)
        assertNotNull(onDueDay)
        assertEquals(0, onDueDay!!.daysUntilDue)
    }

    @Test
    fun `findUpcomingDueMatch rolls accurately across year and month boundaries`() {
        // Dec 30 with due day 1 and 2-day advance -> matches Jan 1, 2027
        val yearRollover = ReminderScheduleCalculator.findUpcomingDueMatch(2026, 12, 30, configuredDueDay = 1, advanceDays = 2)
        assertNotNull(yearRollover)
        assertEquals("2027-01", yearRollover!!.billingMonthKey)
        assertEquals(1, yearRollover.dueDay)
        assertEquals(2, yearRollover.daysUntilDue)
    }

    @Test
    fun `findUpcomingDueMatch handles February rollover and disabled due day`() {
        assertNull(ReminderScheduleCalculator.findUpcomingDueMatch(2027, 2, 27, configuredDueDay = 0, advanceDays = 2))
        // Non-leap Feb 27 + 2 days = Mar 1
        val febRollover = ReminderScheduleCalculator.findUpcomingDueMatch(2027, 2, 27, configuredDueDay = 1, advanceDays = 2)
        assertNotNull(febRollover)
        assertEquals("2027-03", febRollover!!.billingMonthKey)
        assertEquals(2, febRollover.daysUntilDue)
    }

    @Test
    fun `buildItemNotificationKey creates distinct keys per loan and billing month`() {
        val k1 = ReminderScheduleCalculator.buildItemNotificationKey("EMI", "loan_home", "2027-01")
        val k2 = ReminderScheduleCalculator.buildItemNotificationKey("EMI", "loan_car", "2027-01")
        val k3 = ReminderScheduleCalculator.buildItemNotificationKey("EMI", "loan_home", "2027-02")
        assertEquals("EMI_loan_home_2027-01", k1)
        assertTrue(k1 != k2 && k1 != k3)
    }

    @Test
    fun `computeInitialDelayMillis schedules later today or tomorrow when hour passed`() {
        val morning7am = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 13, 7, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals(2L * 60L * 60L * 1000L, ReminderScheduleCalculator.computeInitialDelayMillis(morning7am, targetHour = 9))

        val noon12pm = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 13, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals(21L * 60L * 60L * 1000L, ReminderScheduleCalculator.computeInitialDelayMillis(noon12pm, targetHour = 9))
    }

    @Test
    fun `buildGroupedEmiCopy formats single and multi-loan notifications in English and Hindi`() {
        val home = ScheduledEmiItem("l1", "Home Loan", 24000.0, 5, 1, "2027-01")
        val car = ScheduledEmiItem("l2", "Car Loan", 8500.0, 6, 2, "2027-01")

        val singleEn = ReminderScheduleCalculator.buildGroupedEmiCopy(listOf(home), isHindi = false)!!
        assertTrue(singleEn.title.contains("Home Loan"))
        assertTrue(singleEn.title.contains("Due Tomorrow"))
        assertTrue(singleEn.body.contains("24,000"))

        val groupedEn = ReminderScheduleCalculator.buildGroupedEmiCopy(listOf(home, car), isHindi = false)!!
        assertTrue(groupedEn.title.contains("2 Upcoming EMIs"))
        assertTrue(groupedEn.title.contains("32,500"))
        assertTrue(groupedEn.body.contains("Car Loan"))

        val singleHi = ReminderScheduleCalculator.buildGroupedEmiCopy(listOf(home), isHindi = true)!!
        assertTrue(singleHi.title.contains("Home Loan"))
        assertTrue(singleHi.body.contains("24,000"))
    }

    @Test
    fun `buildGroupedSipCopy formats single and multi-SIP notifications with optional amount`() {
        val sip1 = ScheduledSipItem("i1", "Nifty 50 Index", 5000.0, 10, 0, "2027-01")
        val sip2 = ScheduledSipItem("i2", "PPF Account", 0.0, 10, 0, "2027-01")

        val singleEn = ReminderScheduleCalculator.buildGroupedSipCopy(listOf(sip1), isHindi = false)!!
        assertTrue(singleEn.title.contains("Due Today"))
        assertTrue(singleEn.body.contains("5,000"))

        val groupedEn = ReminderScheduleCalculator.buildGroupedSipCopy(listOf(sip1, sip2), isHindi = false)!!
        assertTrue(groupedEn.title.contains("2 Upcoming SIPs"))
        assertTrue(groupedEn.body.contains("PPF Account"))
    }

    @Test
    fun `buildTestReminderCopy reports configured loan and SIP counts`() {
        val copy = ReminderScheduleCalculator.buildTestReminderCopy(scheduledLoanCount = 2, scheduledSipCount = 3, advanceDays = 2, isHindi = false)
        assertTrue(copy.body.contains("2 loan EMI"))
        assertTrue(copy.body.contains("3 SIP"))
    }
}