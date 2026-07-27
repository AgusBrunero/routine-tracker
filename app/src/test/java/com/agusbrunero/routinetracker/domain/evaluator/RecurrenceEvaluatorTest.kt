package com.agusbrunero.routinetracker.domain.evaluator

import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.ValueType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RecurrenceEvaluatorTest {

    @Test
    fun dailyCustom_matchesSelectedDaysOfWeek() {
        // Mon(1) + Wed(4) + Fri(16) = 21 bitmask
        val bitmask = 1 or 4 or 16
        val routine = Routine(
            id = 1,
            title = "Gym",
            valueType = ValueType.CHECKBOX,
            recurrenceType = RecurrenceType.DAILY_CUSTOM,
            daysOfWeekBitmask = bitmask,
            startDate = LocalDate.of(2026, 1, 1) // Thursday
        )

        // 2026-01-05 is Monday -> Should be true
        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 1, 5)))
        // 2026-01-06 is Tuesday -> Should be false
        assertFalse(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 1, 6)))
        // 2026-01-07 is Wednesday -> Should be true
        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 1, 7)))
        // 2026-01-09 is Friday -> Should be true
        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 1, 9)))
    }

    @Test
    fun weeklyCustom_matchesIntervalAndSelectedDay() {
        // Sunday (64)
        val routine = Routine(
            id = 2,
            title = "Weekly Review",
            valueType = ValueType.CHECKBOX,
            recurrenceType = RecurrenceType.WEEKLY_CUSTOM,
            daysOfWeekBitmask = 64,
            recurrenceInterval = 2, // Every 2 weeks
            startDate = LocalDate.of(2026, 1, 4) // Sunday
        )

        // Week 0 Sunday (2026-01-04) -> true
        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 1, 4)))
        // Week 1 Sunday (2026-01-11) -> false (every 2 weeks)
        assertFalse(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 1, 11)))
        // Week 2 Sunday (2026-01-18) -> true
        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 1, 18)))
    }

    @Test
    fun monthly_matchesDayOfMonth() {
        val routine = Routine(
            id = 3,
            title = "Pay Rent",
            valueType = ValueType.CHECKBOX,
            recurrenceType = RecurrenceType.MONTHLY,
            dayOfMonth = 15,
            startDate = LocalDate.of(2026, 1, 15)
        )

        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 1, 15)))
        assertFalse(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 1, 16)))
        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 2, 15)))
    }

    @Test
    fun monthly_handlesShortMonthsGracefully() {
        // Scheduled on 31st
        val routine = Routine(
            id = 4,
            title = "End of Month Savings",
            valueType = ValueType.CHECKBOX,
            recurrenceType = RecurrenceType.MONTHLY,
            dayOfMonth = 31,
            startDate = LocalDate.of(2026, 1, 31)
        )

        // Jan 31 -> true
        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 1, 31)))
        // Feb 2026 has 28 days -> Feb 28 should be true
        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 2, 28)))
        assertFalse(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 2, 27)))
    }

    @Test
    fun oneTime_matchesOnlyStartDate() {
        val startDate = LocalDate.of(2026, 5, 10)
        val routine = Routine(
            id = 5,
            title = "Dentist Appointment",
            valueType = ValueType.CHECKBOX,
            recurrenceType = RecurrenceType.ONE_TIME,
            startDate = startDate
        )

        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, startDate))
        assertFalse(RecurrenceEvaluator.isRoutineDueOnDate(routine, startDate.plusDays(1)))
        assertFalse(RecurrenceEvaluator.isRoutineDueOnDate(routine, startDate.minusDays(1)))
    }

    @Test
    fun dateOutsideStartAndEndRange_returnsFalse() {
        val routine = Routine(
            id = 6,
            title = "Summer Habit",
            valueType = ValueType.CHECKBOX,
            recurrenceType = RecurrenceType.DAILY_CUSTOM,
            daysOfWeekBitmask = 127,
            startDate = LocalDate.of(2026, 6, 1),
            endDate = LocalDate.of(2026, 8, 31)
        )

        assertFalse(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 5, 31)))
        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 6, 1)))
        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 8, 31)))
        assertFalse(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 9, 1)))
    }
}
