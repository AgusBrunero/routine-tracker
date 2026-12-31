package com.agusbrunero.routinetracker.features.routines.editor

import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.RoutineBanner
import com.agusbrunero.routinetracker.core.model.RoutineIcon
import com.agusbrunero.routinetracker.core.model.ValueType
import java.time.LocalDate
import java.time.LocalTime

data class RoutineEditorUiState(
    val original: Routine? = null,
    val title: String = "",
    val banner: RoutineBanner = RoutineBanner.BLUE,
    val icon: RoutineIcon? = null,
    val photo: BannerPhoto? = null,
    val draft: BannerDraft? = null,
    val importingPhoto: Boolean = false,
    val photoError: Boolean = false,
    val description: String = "",
    val valueType: ValueType = ValueType.CHECKBOX,
    val targetValue: String = "",
    val unit: String = "",
    val recurrenceType: RecurrenceType = RecurrenceType.DAYS_OF_WEEK,
    val daysOfWeekBitmask: Int = 127, // All 7 days by default
    val recurrenceInterval: Int = 1,
    val dayOfMonth: Int = 1,
    val yearMonth: Int = 1, // Month of year (1-12)
    val yearDay: Int = 1,
    val startDate: LocalDate = LocalDate.now(),
    val carryOverEnabled: Boolean = false,
    val reminderTime: LocalTime? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val targetError: Boolean = false,
    val titleError: Boolean = false,
    val daysOfWeekError: Boolean = false,
    val recurrenceIntervalError: Boolean = false
) {
    val isEditing get() = original != null
    val maxYearDay get() = java.time.Month.of(yearMonth).maxLength()
}
