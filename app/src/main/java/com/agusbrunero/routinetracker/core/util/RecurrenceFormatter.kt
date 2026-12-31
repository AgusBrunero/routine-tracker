package com.agusbrunero.routinetracker.core.util

import android.content.Context
import com.agusbrunero.routinetracker.R
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

object RecurrenceFormatter {
    fun formatRecurrence(context: Context, routine: Routine): String {
        val locale = context.resources.configuration.locales[0]
        val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        return when (routine.recurrenceType) {
            RecurrenceType.DAYS_OF_WEEK -> if (routine.daysOfWeekBitmask == 127) context.getString(R.string.schedule_daily)
                else DayOfWeek.entries.filter { routine.daysOfWeekBitmask and (1 shl (it.value - 1)) != 0 }
                    .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, locale) }
            RecurrenceType.MONTHLY -> {
                val day = routine.dayOfMonth ?: routine.startDate.dayOfMonth
                context.getString(if (day > 28) R.string.schedule_monthly_short else R.string.schedule_monthly, day)
            }
            RecurrenceType.YEARLY -> {
                val date = routine.dayOfYear?.atYear(2024) ?: routine.startDate
                if (date.monthValue == 2 && date.dayOfMonth == 29) {
                    context.getString(R.string.schedule_last_february)
                } else {
                    val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "MMMd")
                    val formatted = DateTimeFormatter.ofPattern(pattern, locale).format(date)
                    context.getString(R.string.schedule_yearly, formatted)
                }
            }
            RecurrenceType.ONE_TIME -> context.getString(R.string.schedule_once, routine.startDate.format(dateFormatter))
            RecurrenceType.EVERY_N_DAYS -> if (routine.recurrenceInterval == 1) context.getString(R.string.schedule_daily)
                else context.resources.getQuantityString(R.plurals.schedule_interval, routine.recurrenceInterval, routine.recurrenceInterval)
        }
    }
}
