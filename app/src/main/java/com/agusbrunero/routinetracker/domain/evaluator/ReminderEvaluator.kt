package com.agusbrunero.routinetracker.domain.evaluator

import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

object ReminderEvaluator {
    /** Local wall time. A DST gap shifts forward, an overlap fires only at its first offset. */
    fun nextAfter(routine: Routine, now: ZonedDateTime): ZonedDateTime? {
        val time = routine.reminderTime ?: return null
        if (routine.isArchived) return null
        val today = now.toLocalDate()
        val first = maxOf(routine.startDate, if (today.atTime(time).atZone(now.zone).isAfter(now)) {
            today
        } else {
            today.plusDays(1)
        })
        if (routine.endDate != null && first > routine.endDate) return null

        val date = when (routine.recurrenceType) {
            RecurrenceType.ONE_TIME -> routine.startDate.takeIf { it >= first }
            RecurrenceType.DAYS_OF_WEEK -> (0L..6L).asSequence().map(first::plusDays)
                .firstOrNull { RecurrenceEvaluator.isRoutineDueOnDate(routine, it) }
            RecurrenceType.EVERY_N_DAYS -> {
                val interval = routine.recurrenceInterval.coerceAtLeast(1)
                val elapsed = ChronoUnit.DAYS.between(routine.startDate, first)
                first.plusDays((interval - elapsed % interval) % interval)
            }
            RecurrenceType.MONTHLY -> {
                val day = routine.dayOfMonth ?: routine.startDate.dayOfMonth
                val month = if (first.dayOfMonth > day) first.plusMonths(1) else first
                month.withDayOfMonth(day.coerceIn(1, month.lengthOfMonth()))
            }
            RecurrenceType.YEARLY -> {
                val candidate = RecurrenceEvaluator.yearlyDate(routine, first.year)
                if (candidate >= first) candidate else RecurrenceEvaluator.yearlyDate(routine, first.year + 1)
            }
        } ?: return null
        if (!RecurrenceEvaluator.isRoutineDueOnDate(routine, date)) return null
        return date.atTime(time).atZone(now.zone)
    }

    /** Include other reminders delayed by the OS, but never replay yesterday's backlog. */
    fun isDue(routine: Routine, alarmMillis: Long, now: ZonedDateTime): Boolean {
        val time = routine.reminderTime ?: return false
        val today = now.toLocalDate()
        val due = today.atTime(time).atZone(now.zone)
        return due.toInstant().toEpochMilli() >= alarmMillis && !due.isAfter(now) &&
            RecurrenceEvaluator.isRoutineDueOnDate(routine, today)
    }
}
