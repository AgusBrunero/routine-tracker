package com.agusbrunero.routinetracker.core.util

import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import java.time.format.DateTimeFormatter

object RecurrenceFormatter {
    private val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")
    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d")

    fun formatRecurrence(routine: Routine): String {
        return when (routine.recurrenceType) {
            RecurrenceType.DAYS_OF_WEEK -> {
                if (routine.daysOfWeekBitmask == 127) {
                    "Every day"
                } else {
                    val days = getDaysOfWeekNames(routine.daysOfWeekBitmask)
                    days.joinToString(", ")
                }
            }
            RecurrenceType.MONTHLY -> {
                val day = routine.dayOfMonth ?: 1
                if (day > 28) {
                    "Monthly (Day $day, last day if shorter)"
                } else {
                    "Monthly (Day $day)"
                }
            }
            RecurrenceType.YEARLY -> {
                val monthDayStr = routine.dayOfYear?.let { md ->
                    shortDateFormatter.format(md.atYear(2024))
                } ?: routine.startDate.format(shortDateFormatter)
                "Yearly ($monthDayStr)"
            }
            RecurrenceType.ONE_TIME -> {
                "One-time (${routine.startDate.format(dateFormatter)})"
            }
            RecurrenceType.EVERY_N_DAYS -> {
                val interval = routine.recurrenceInterval
                if (interval == 1) "Every day" else "Every $interval days"
            }
        }
    }

    fun getDaysOfWeekNames(bitmask: Int): List<String> {
        val days = mutableListOf<String>()
        if (bitmask and 1 != 0) days.add("Mon")
        if (bitmask and 2 != 0) days.add("Tue")
        if (bitmask and 4 != 0) days.add("Wed")
        if (bitmask and 8 != 0) days.add("Thu")
        if (bitmask and 16 != 0) days.add("Fri")
        if (bitmask and 32 != 0) days.add("Sat")
        if (bitmask and 64 != 0) days.add("Sun")
        return days
    }
}
