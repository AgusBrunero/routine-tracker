package com.agusbrunero.routinetracker.domain.evaluator

import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.RoutineCompletion
import com.agusbrunero.routinetracker.core.model.ValueType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CarryOverEngineTest {

    @Test
    fun carryOverWindowIncludesDayThirtyButNotDayThirtyOne() {
        val today = LocalDate.of(2026, 9, 10)
        val routine = Routine(id = 1, title = "Once", valueType = ValueType.CHECKBOX,
            recurrenceType = RecurrenceType.ONE_TIME, startDate = today.minusDays(30), carryOverEnabled = true)
        assertEquals(1, CarryOverEngine.evaluateAgendaForDate(today, listOf(routine), emptyList()).size)
        assertTrue(CarryOverEngine.evaluateAgendaForDate(today.plusDays(1), listOf(routine), emptyList()).isEmpty())
    }

    @Test
    fun completingLatestOverdueOccurrenceRevealsOlderPendingOccurrence() {
        val today = LocalDate.of(2026, 9, 10)
        val routine = Routine(id = 1, title = "Daily", valueType = ValueType.CHECKBOX,
            recurrenceType = RecurrenceType.DAYS_OF_WEEK, startDate = today.minusDays(3), carryOverEnabled = true)
        val completedYesterday = RoutineCompletion(routineId = 1, date = today.minusDays(1), isCompleted = true)
        val agenda = CarryOverEngine.evaluateAgendaForDate(today, listOf(routine), listOf(completedYesterday))
        assertEquals(today.minusDays(2), agenda.single { it.isCarriedOver }.originalDate)
        assertFalse(agenda.single { !it.isCarriedOver }.isCompleted)
    }

    @Test
    fun archivedRoutinesNeverAppearEvenWithPendingHistory() {
        val today = LocalDate.of(2026, 9, 10)
        val routine = Routine(id = 1, title = "Archived", valueType = ValueType.CHECKBOX,
            recurrenceType = RecurrenceType.DAYS_OF_WEEK, startDate = today.minusDays(3),
            carryOverEnabled = true, isArchived = true)
        assertTrue(CarryOverEngine.evaluateAgendaForDate(today, listOf(routine), emptyList()).isEmpty())
    }

    @Test
    fun evaluateAgenda_carriesOverUncompletedTaskFromPreviousDay() {
        val startDate = LocalDate.of(2026, 1, 1) // Thursday
        val today = LocalDate.of(2026, 1, 2)     // Friday

        val routine = Routine(
            id = 1,
            title = "Read 10 pages",
            valueType = ValueType.NUMERIC,
            recurrenceType = RecurrenceType.DAYS_OF_WEEK,
            daysOfWeekBitmask = 127, // All days
            startDate = startDate,
            carryOverEnabled = true
        )

        // No completion recorded for 2026-01-01 (Thursday)
        val agenda = CarryOverEngine.evaluateAgendaForDate(
            targetDate = today,
            routines = listOf(routine),
            completions = emptyList()
        )

        // Should have 2 items: 1 for today (due Friday) and 1 carried over from Thursday
        assertEquals(2, agenda.size)

        val scheduledToday = agenda.find { !it.isCarriedOver }
        val carriedOver = agenda.find { it.isCarriedOver }

        assertTrue(scheduledToday != null)
        assertEquals(today, scheduledToday?.originalDate)

        assertTrue(carriedOver != null)
        assertEquals(startDate, carriedOver?.originalDate)
        assertFalse(carriedOver!!.isCompleted)
    }

    @Test
    fun evaluateAgenda_doesNotCarryOverIfCompletedOnPreviousDay() {
        val yesterday = LocalDate.of(2026, 1, 1)
        val today = LocalDate.of(2026, 1, 2)

        val routine = Routine(
            id = 1,
            title = "Read 10 pages",
            valueType = ValueType.NUMERIC,
            recurrenceType = RecurrenceType.DAYS_OF_WEEK,
            daysOfWeekBitmask = 127,
            startDate = yesterday,
            carryOverEnabled = true
        )

        val yesterdayCompletion = RoutineCompletion(
            id = 100,
            routineId = 1,
            date = yesterday,
            isCompleted = true,
            numericValue = 10f
        )

        val agenda = CarryOverEngine.evaluateAgendaForDate(
            targetDate = today,
            routines = listOf(routine),
            completions = listOf(yesterdayCompletion)
        )

        // Should have only 1 item (today's scheduled routine), no carry-over
        assertEquals(1, agenda.size)
        assertFalse(agenda[0].isCarriedOver)
        assertEquals(today, agenda[0].targetDate)
    }

    @Test
    fun evaluateAgenda_doesNotCarryOverIfCarryOverDisabled() {
        val yesterday = LocalDate.of(2026, 1, 1)
        val today = LocalDate.of(2026, 1, 2)

        val routine = Routine(
            id = 2,
            title = "Meditate",
            valueType = ValueType.CHECKBOX,
            recurrenceType = RecurrenceType.DAYS_OF_WEEK,
            daysOfWeekBitmask = 127,
            startDate = yesterday,
            carryOverEnabled = false
        )

        val agenda = CarryOverEngine.evaluateAgendaForDate(
            targetDate = today,
            routines = listOf(routine),
            completions = emptyList()
        )

        assertEquals(1, agenda.size)
        assertFalse(agenda[0].isCarriedOver)
    }
}
