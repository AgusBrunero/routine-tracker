package com.agusbrunero.routinetracker.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.RoutineBanner
import com.agusbrunero.routinetracker.core.model.RoutineIcon
import com.agusbrunero.routinetracker.core.model.ValueType
import java.time.LocalDate
import java.time.LocalTime
import java.time.MonthDay

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "banner", defaultValue = "'BLUE'")
    val banner: RoutineBanner = RoutineBanner.BLUE,
    @ColumnInfo(name = "icon")
    val icon: RoutineIcon? = null,
    @ColumnInfo(name = "description")
    val description: String?,
    @ColumnInfo(name = "value_type")
    val valueType: ValueType,
    @ColumnInfo(name = "target_value")
    val targetValue: Float?,
    @ColumnInfo(name = "unit")
    val unit: String?,
    @ColumnInfo(name = "recurrence_type")
    val recurrenceType: RecurrenceType,
    @ColumnInfo(name = "days_of_week_bitmask")
    val daysOfWeekBitmask: Int,
    @ColumnInfo(name = "recurrence_interval")
    val recurrenceInterval: Int,
    @ColumnInfo(name = "day_of_month")
    val dayOfMonth: Int?,
    @ColumnInfo(name = "day_of_year")
    val dayOfYear: MonthDay?,
    @ColumnInfo(name = "start_date")
    val startDate: LocalDate,
    @ColumnInfo(name = "end_date")
    val endDate: LocalDate?,
    @ColumnInfo(name = "carry_over_enabled")
    val carryOverEnabled: Boolean,
    @ColumnInfo(name = "reminder_time")
    val reminderTime: LocalTime?,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean = false,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

fun RoutineEntity.toExternalModel(): Routine = Routine(
    id = id,
    title = title,
    banner = banner,
    icon = icon,
    description = description,
    valueType = valueType,
    targetValue = targetValue,
    unit = unit,
    recurrenceType = recurrenceType,
    daysOfWeekBitmask = daysOfWeekBitmask,
    recurrenceInterval = recurrenceInterval,
    dayOfMonth = dayOfMonth,
    dayOfYear = dayOfYear,
    startDate = startDate,
    endDate = endDate,
    carryOverEnabled = carryOverEnabled,
    reminderTime = reminderTime,
    isArchived = isArchived,
    createdAt = createdAt
)

fun Routine.toEntity(): RoutineEntity = RoutineEntity(
    id = id,
    title = title,
    banner = banner,
    icon = icon,
    description = description,
    valueType = valueType,
    targetValue = targetValue,
    unit = unit,
    recurrenceType = recurrenceType,
    daysOfWeekBitmask = daysOfWeekBitmask,
    recurrenceInterval = recurrenceInterval,
    dayOfMonth = dayOfMonth,
    dayOfYear = dayOfYear,
    startDate = startDate,
    endDate = endDate,
    carryOverEnabled = carryOverEnabled,
    reminderTime = reminderTime,
    isArchived = isArchived,
    createdAt = createdAt
)
