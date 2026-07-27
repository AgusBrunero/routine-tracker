package com.agusbrunero.routinetracker.domain.evaluator

import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object RecurrenceEvaluator {

    /**
     * Determines whether a routine is scheduled/due on a specific target date.
     */
    fun isRoutineDueOnDate(routine: Routine, targetDate: LocalDate): Boolean {
        if (targetDate.isBefore(routine.startDate)) return false
        if (routine.endDate != null && targetDate.isAfter(routine.endDate)) return false
        if (routine.isArchived) return false

        return when (routine.recurrenceType) {
            RecurrenceType.DAILY_CUSTOM -> {
                isDayOfWeekMatch(routine.daysOfWeekBitmask, targetDate)
            }
            RecurrenceType.WEEKLY_CUSTOM -> {
                if (!isDayOfWeekMatch(routine.daysOfWeekBitmask, targetDate)) return false
                val weeksDiff = ChronoUnit.WEEKS.between(routine.startDate, targetDate)
                weeksDiff >= 0 && weeksDiff % routine.recurrenceInterval == 0L
            }
            RecurrenceType.MONTHLY -> {
                val targetDay = routine.dayOfMonth ?: routine.startDate.dayOfMonth
                val lengthOfMonth = targetDate.lengthOfMonth()
                val effectiveDay = if (targetDay > lengthOfMonth) lengthOfMonth else targetDay
                
                if (targetDate.dayOfMonth != effectiveDay) return false
                val monthsDiff = ChronoUnit.MONTHS.between(routine.startDate.withDayOfMonth(1), targetDate.withDayOfMonth(1))
                monthsDiff >= 0 && monthsDiff % routine.recurrenceInterval == 0L
            }
            RecurrenceType.YEARLY -> {
                val isMonthDayMatch = targetDate.month == routine.startDate.month &&
                        targetDate.dayOfMonth == routine.startDate.dayOfMonth
                if (!isMonthDayMatch) return false
                val yearsDiff = ChronoUnit.YEARS.between(routine.startDate.withDayOfYear(1), targetDate.withDayOfYear(1))
                yearsDiff >= 0 && yearsDiff % routine.recurrenceInterval == 0L
            }
            RecurrenceType.ONE_TIME -> {
                targetDate == routine.startDate
            }
        }
    }

    private fun isDayOfWeekMatch(daysOfWeekBitmask: Int, date: LocalDate): Boolean {
        // java.time.DayOfWeek: MON=1, TUE=2, WED=3, THU=4, FRI=5, SAT=6, SUN=7
        val dayBit = 1 shl (date.dayOfWeek.value - 1)
        return (daysOfWeekBitmask and dayBit) != 0
    }
}
