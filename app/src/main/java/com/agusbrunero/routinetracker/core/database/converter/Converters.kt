package com.agusbrunero.routinetracker.core.database.converter

import androidx.room.TypeConverter
import com.agusbrunero.routinetracker.core.model.RatingLevel
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.RoutineBanner
import com.agusbrunero.routinetracker.core.model.RoutineIcon
import com.agusbrunero.routinetracker.core.model.ValueType
import java.time.LocalDate
import java.time.LocalTime
import java.time.MonthDay
import java.time.format.DateTimeFormatter

class Converters {

    @TypeConverter
    fun fromBanner(banner: RoutineBanner): String = banner.name

    @TypeConverter
    fun toBanner(value: String): RoutineBanner = RoutineBanner.valueOf(value)

    @TypeConverter
    fun fromIcon(icon: RoutineIcon?): String? = icon?.name

    @TypeConverter
    fun toIcon(value: String?): RoutineIcon? = value?.let(RoutineIcon::valueOf)

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val timeFormatter = DateTimeFormatter.ISO_LOCAL_TIME

    @TypeConverter
    fun fromLocalDate(date: LocalDate?): String? = date?.format(dateFormatter)

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it, dateFormatter) }

    @TypeConverter
    fun fromLocalTime(time: LocalTime?): String? = time?.format(timeFormatter)

    @TypeConverter
    fun toLocalTime(value: String?): LocalTime? = value?.let { LocalTime.parse(it, timeFormatter) }

    @TypeConverter
    fun fromMonthDay(monthDay: MonthDay?): String? = monthDay?.toString()

    @TypeConverter
    fun toMonthDay(value: String?): MonthDay? = value?.let { MonthDay.parse(it) }

    @TypeConverter
    fun fromValueType(valueType: ValueType?): String? = valueType?.name

    @TypeConverter
    fun toValueType(value: String?): ValueType? = value?.let { ValueType.valueOf(it) }

    @TypeConverter
    fun fromRecurrenceType(type: RecurrenceType?): String? = type?.name

    @TypeConverter
    fun toRecurrenceType(value: String?): RecurrenceType? = value?.let { RecurrenceType.valueOf(it) }

    @TypeConverter
    fun fromRatingLevel(level: RatingLevel?): String? = level?.name

    @TypeConverter
    fun toRatingLevel(value: String?): RatingLevel? = value?.let { RatingLevel.valueOf(it) }
}
