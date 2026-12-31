package com.agusbrunero.routinetracker.domain.evaluator

import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.ValueType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay

class RecurrenceEvaluatorTest {

    @Test
    fun daysOfWeek_matchesSelectedDaysOfWeek() {
        // Mon(1) + Wed(4) + Fri(16) = 21 bitmask
        val bitmask = 1 or 4 or 16
        val routine = Routine(
            id = 1,
            title = "Gym",
            valueType = ValueType.CHECKBOX,
            recurrenceType = RecurrenceType.DAYS_OF_WEEK,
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
    fun yearly_matchesDayOfYear() {
        val routine = Routine(
            id = 5,
            title = "Birthday",
            valueType = ValueType.CHECKBOX,
            recurrenceType = RecurrenceType.YEARLY,
            dayOfYear = MonthDay.of(8, 15),
            startDate = LocalDate.of(2026, 1, 1)
        )

        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 8, 15)))
        assertFalse(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 8, 16)))
        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2027, 8, 15)))
    }

    @Test
    fun leapDayOccursOnceOnTheLastDayOfFebruary() {
        val routine = Routine(
            title = "Anniversary", valueType = ValueType.CHECKBOX,
            recurrenceType = RecurrenceType.YEARLY, dayOfYear = MonthDay.of(2, 29),
            startDate = LocalDate.of(2024, 2, 29)
        )
        for (rule in listOf(routine, routine.copy(dayOfYear = null))) {
            fun due(date: String) = RecurrenceEvaluator.isRoutineDueOnDate(rule, LocalDate.parse(date))
            assertFalse(due("2023-02-28"))
            assertTrue(due("2025-02-28"))
            assertFalse(due("2025-03-01"))
            assertFalse(due("2028-02-28"))
            assertTrue(due("2028-02-29"))
            assertTrue(due("2100-02-28"))
        }
    }

    @Test
    fun oneTime_matchesOnlyStartDate() {
        val startDate = LocalDate.of(2026, 5, 10)
        val routine = Routine(
            id = 6,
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
    fun everyNDays_matchesIntervalFromStartDate() {
        val startDate = LocalDate.of(2026, 1, 1)
        val routine = Routine(
            id = 7,
            title = "Water Plants",
            valueType = ValueType.CHECKBOX,
            recurrenceType = RecurrenceType.EVERY_N_DAYS,
            recurrenceInterval = 3,
            startDate = startDate
        )

        // Day 0 (Jan 1) -> true
        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 1, 1)))
        // Day 1 (Jan 2) -> false
        assertFalse(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 1, 2)))
        // Day 2 (Jan 3) -> false
        assertFalse(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 1, 3)))
        // Day 3 (Jan 4) -> true
        assertTrue(RecurrenceEvaluator.isRoutineDueOnDate(routine, LocalDate.of(2026, 1, 4)))
    }

    @Test
    fun dateOutsideStartAndEndRange_returnsFalse() {
        val routine = Routine(
            id = 8,
            title = "Summer Habit",
            valueType = ValueType.CHECKBOX,
            recurrenceType = RecurrenceType.DAYS_OF_WEEK,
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
