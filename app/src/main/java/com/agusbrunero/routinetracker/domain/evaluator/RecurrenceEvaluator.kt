package com.agusbrunero.routinetracker.domain.evaluator

import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import java.time.LocalDate
import java.time.MonthDay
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
            RecurrenceType.DAYS_OF_WEEK -> {
                isDayOfWeekMatch(routine.daysOfWeekBitmask, targetDate)
            }
            RecurrenceType.MONTHLY -> {
                val targetDay = routine.dayOfMonth ?: routine.startDate.dayOfMonth
                val lengthOfMonth = targetDate.lengthOfMonth()
                val effectiveDay = if (targetDay > lengthOfMonth) lengthOfMonth else targetDay
                targetDate.dayOfMonth == effectiveDay
            }
            RecurrenceType.YEARLY -> targetDate == yearlyDate(routine, targetDate.year)
            RecurrenceType.ONE_TIME -> {
                targetDate == routine.startDate
            }
            RecurrenceType.EVERY_N_DAYS -> {
                val daysDiff = ChronoUnit.DAYS.between(routine.startDate, targetDate)
                val interval = routine.recurrenceInterval.coerceAtLeast(1)
                daysDiff >= 0 && daysDiff % interval == 0L
            }
        }
    }

    // MonthDay.atYear resolves February 29 to February 28 in common years.
    internal fun yearlyDate(routine: Routine, year: Int): LocalDate =
        (routine.dayOfYear ?: MonthDay.from(routine.startDate)).atYear(year)

    private fun isDayOfWeekMatch(daysOfWeekBitmask: Int, date: LocalDate): Boolean {
        // java.time.DayOfWeek: MON=1, TUE=2, WED=3, THU=4, FRI=5, SAT=6, SUN=7
        val dayBit = 1 shl (date.dayOfWeek.value - 1)
        return (daysOfWeekBitmask and dayBit) != 0
    }
}
