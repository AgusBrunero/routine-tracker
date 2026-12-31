package com.agusbrunero.routinetracker.domain.evaluator

import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.ValueType
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.MonthDay
import java.time.ZonedDateTime

class ReminderEvaluatorTest {
    private val now = ZonedDateTime.parse("2026-01-05T09:00Z") // Monday
    private val daily = Routine(
        title = "Run", valueType = ValueType.CHECKBOX,
        recurrenceType = RecurrenceType.DAYS_OF_WEEK, startDate = now.toLocalDate(),
        reminderTime = now.toLocalTime()
    )

    @Test fun strictlyFutureAndBounded() {
        assertEquals(now, ReminderEvaluator.nextAfter(daily, now.minusSeconds(1)))
        assertEquals(now.plusDays(1), ReminderEvaluator.nextAfter(daily, now))
        assertEquals(now.plusDays(7), ReminderEvaluator.nextAfter(daily.copy(daysOfWeekBitmask = 1), now))
        assertNull(ReminderEvaluator.nextAfter(daily.copy(daysOfWeekBitmask = 0), now))
        assertNull(ReminderEvaluator.nextAfter(daily.copy(endDate = daily.startDate), now))
        assertNull(ReminderEvaluator.nextAfter(daily.copy(isArchived = true), now))
        assertNull(ReminderEvaluator.nextAfter(daily.copy(reminderTime = null), now))
    }

    @Test fun oneTimeDoesNotRepeatOrScheduleCarryOver() {
        val once = daily.copy(recurrenceType = RecurrenceType.ONE_TIME, carryOverEnabled = true)
        assertEquals(now, ReminderEvaluator.nextAfter(once, now.minusYears(2)))
        assertNull(ReminderEvaluator.nextAfter(once, now))
    }

    @Test fun intervalAnchoredEvenBeforeStart() {
        val interval = daily.copy(recurrenceType = RecurrenceType.EVERY_N_DAYS, recurrenceInterval = 365)
        assertEquals(now, ReminderEvaluator.nextAfter(interval, now.minusDays(50)))
        assertEquals(now.plusDays(365), ReminderEvaluator.nextAfter(interval, now.plusDays(54)))
    }

    @Test fun monthEndAndLeapYearsMatchAgenda() {
        val monthly = daily.copy(recurrenceType = RecurrenceType.MONTHLY, dayOfMonth = 31)
        val feb = ZonedDateTime.parse("2026-02-28T09:00Z")
        assertEquals(feb, ReminderEvaluator.nextAfter(monthly, feb.minusDays(2)))
        assertEquals(LocalDate.of(2026, 3, 31), ReminderEvaluator.nextAfter(monthly, feb)?.toLocalDate())
        val leap = daily.copy(recurrenceType = RecurrenceType.YEARLY, dayOfYear = MonthDay.of(2, 29))
        assertEquals(feb, ReminderEvaluator.nextAfter(leap, feb.minusSeconds(1)))
        assertTrue(ReminderEvaluator.isDue(leap, feb.toInstant().toEpochMilli(), feb))
        assertEquals(feb.plusYears(1), ReminderEvaluator.nextAfter(leap, feb))
        assertEquals(ZonedDateTime.parse("2028-02-29T09:00Z"), ReminderEvaluator.nextAfter(leap, feb.plusYears(1)))
        assertEquals(ZonedDateTime.parse("2100-02-28T09:00Z"),
            ReminderEvaluator.nextAfter(leap, ZonedDateTime.parse("2099-03-01T00:00Z")))
        assertNull(ReminderEvaluator.nextAfter(leap.copy(endDate = feb.toLocalDate()), feb))
    }

    @Test fun daylightSavingGapAndOverlap() {
        val gap = ZonedDateTime.parse("2026-03-08T01:59-05:00[America/New_York]")
        assertEquals(LocalTime.of(3, 30), ReminderEvaluator.nextAfter(
            daily.copy(reminderTime = LocalTime.of(2, 30)), gap
        )?.toLocalTime())
        val overlap = ZonedDateTime.parse("2026-11-01T01:30-04:00[America/New_York]")
        assertEquals(overlap.plusDays(1), ReminderEvaluator.nextAfter(
            daily.copy(reminderTime = overlap.toLocalTime()), overlap
        ))
    }

    @Test fun validatesDelayedAlarmsAgainstCurrentRulesAndTime() {
        val trigger = now.toInstant().toEpochMilli()
        assertTrue(ReminderEvaluator.isDue(daily, trigger, now.plusMinutes(3)))
        assertFalse(ReminderEvaluator.isDue(daily.copy(isArchived = true), trigger, now))
        assertFalse(ReminderEvaluator.isDue(daily.copy(reminderTime = LocalTime.NOON), trigger, now))
        assertFalse(ReminderEvaluator.isDue(daily, trigger + 1, now.plusSeconds(1)))
        assertFalse(ReminderEvaluator.isDue(daily, trigger, now.minusMinutes(1)))
    }
}
