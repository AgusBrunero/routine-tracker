package com.agusbrunero.routinetracker.core.model

import java.time.LocalDate
import java.time.LocalTime
import java.time.MonthDay

data class Routine(
    val id: Long = 0,
    val title: String,
    val banner: RoutineBanner = RoutineBanner.BLUE,
    val icon: RoutineIcon? = null,
    val description: String? = null,
    val valueType: ValueType,
    val targetValue: Float? = null,
    val unit: String? = null,
    val recurrenceType: RecurrenceType,
    val daysOfWeekBitmask: Int = 127, // Default: all days Mon(1) .. Sun(64) -> 127
    val recurrenceInterval: Int = 1,
    val dayOfMonth: Int? = null,
    val dayOfYear: MonthDay? = null,
    val startDate: LocalDate = LocalDate.now(),
    val endDate: LocalDate? = null,
    val carryOverEnabled: Boolean = false,
    val reminderTime: LocalTime? = null,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
