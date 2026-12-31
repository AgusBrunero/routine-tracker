package com.agusbrunero.routinetracker.features.routines.editor

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.RoutineBanner
import com.agusbrunero.routinetracker.core.model.RoutineIcon
import com.agusbrunero.routinetracker.core.model.ValueType
import com.agusbrunero.routinetracker.core.repository.RoutineRepository
import com.agusbrunero.routinetracker.core.util.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.MonthDay
import javax.inject.Inject

@HiltViewModel
class RoutineEditorViewModel @Inject constructor(
    private val routineRepository: RoutineRepository,
    savedStateHandle: SavedStateHandle,
    private val images: BannerImages,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val routineIdArg: Long? = savedStateHandle.get<Long>("routineId")?.takeIf { it > 0 }

    private val _uiState = MutableStateFlow(RoutineEditorUiState())
    val uiState: StateFlow<RoutineEditorUiState> = _uiState.asStateFlow()

    init {
        routineIdArg?.let(::loadExistingRoutine)
    }

    private fun loadExistingRoutine(id: Long) {
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch(ioDispatcher) {
            val routine = routineRepository.getRoutineByIdOneShot(id)
            if (routine != null) {
                val photo = if (routine.banner == RoutineBanner.PHOTO) {
                    routineRepository.getBannerPhoto(id)?.let { images.restore(it) }
                } else null
                val (yMonth, yDay) = routine.dayOfYear?.let { md ->
                    Pair(md.monthValue, md.dayOfMonth)
                } ?: Pair(routine.startDate.monthValue, routine.startDate.dayOfMonth)

                _uiState.update {
                    it.copy(
                        original = routine,
                        title = routine.title,
                        banner = routine.banner,
                        icon = routine.icon,
                        photo = photo,
                        photoError = routine.banner == RoutineBanner.PHOTO && photo == null,
                        description = routine.description ?: "",
                        valueType = routine.valueType,
                        targetValue = routine.targetValue?.toString()?.removeSuffix(".0").orEmpty(),
                        unit = routine.unit ?: "",
                        recurrenceType = routine.recurrenceType,
                        daysOfWeekBitmask = routine.daysOfWeekBitmask,
                        recurrenceInterval = routine.recurrenceInterval,
                        dayOfMonth = routine.dayOfMonth ?: 1,
                        yearMonth = yMonth,
                        yearDay = yDay,
                        startDate = routine.startDate,
                        carryOverEnabled = routine.carryOverEnabled,
                        reminderTime = routine.reminderTime,
                        isLoading = false
                    )
                }
            } else {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onIconChanged(icon: RoutineIcon?) {
        _uiState.update { it.copy(icon = icon) }
    }

    fun onBannerChanged(banner: RoutineBanner) {
        _uiState.update { it.copy(banner = banner, photoError = false) }
    }

    fun onPhotoPicked(uri: Uri) {
        _uiState.update { it.copy(importingPhoto = true, photoError = false) }
        viewModelScope.launch {
            val draft = images.fromPicker(uri)
            _uiState.update { it.copy(draft = draft, importingPhoto = false, photoError = draft == null) }
        }
    }

    fun cancelCrop() {
        _uiState.update { if (it.importingPhoto) it else it.copy(draft = null) }
    }

    fun applyCrop(crop: BannerCrop) {
        val current = _uiState.value
        val draft = current.draft ?: return
        if (current.importingPhoto) return
        _uiState.update { it.copy(importingPhoto = true) }
        viewModelScope.launch {
            val photo = images.render(draft, crop)
            _uiState.update { state ->
                if (photo == null) state.copy(draft = null, importingPhoto = false, photoError = true)
                else state.copy(banner = RoutineBanner.PHOTO, photo = photo, draft = null, importingPhoto = false)
            }
        }
    }

    fun onTitleChanged(title: String) {
        _uiState.update {
            it.copy(
                title = title,
                titleError = false
            )
        }
    }

    fun onDescriptionChanged(description: String) {
        _uiState.update { it.copy(description = description) }
    }

    fun onValueTypeChanged(valueType: ValueType) {
        _uiState.update { it.copy(valueType = valueType, targetError = false) }
    }

    fun onTargetValueChanged(target: String) {
        _uiState.update { it.copy(targetValue = target, targetError = false) }
    }

    fun onUnitChanged(unit: String) {
        _uiState.update { it.copy(unit = unit) }
    }

    fun onRecurrenceTypeChanged(type: RecurrenceType) {
        _uiState.update {
            it.copy(
                recurrenceType = type,
                daysOfWeekError = false,
                recurrenceIntervalError = false
            )
        }
    }

    fun onDayOfWeekToggled(dayBit: Int) {
        _uiState.update { state ->
            val newBitmask = state.daysOfWeekBitmask xor dayBit
            state.copy(
                daysOfWeekBitmask = newBitmask,
                daysOfWeekError = false
            )
        }
    }

    fun onRecurrenceIntervalChanged(interval: Int) {
        _uiState.update {
            it.copy(
                recurrenceInterval = interval,
                recurrenceIntervalError = false
            )
        }
    }

    fun onDayOfMonthChanged(day: Int) {
        if (day in 1..31) {
            _uiState.update { it.copy(dayOfMonth = day) }
        }
    }

    fun onYearMonthChanged(month: Int) {
        if (month in 1..12) {
            _uiState.update { state ->
                val safeDay = state.yearDay.coerceAtMost(java.time.Month.of(month).maxLength())
                state.copy(yearMonth = month, yearDay = safeDay)
            }
        }
    }

    fun onYearDayChanged(day: Int) {
        _uiState.update { state ->
            if (day in 1..state.maxYearDay) {
                state.copy(yearDay = day)
            } else {
                state
            }
        }
    }

    fun onStartDateChanged(date: LocalDate) {
        _uiState.update { it.copy(startDate = date) }
    }

    fun onCarryOverToggled(enabled: Boolean) {
        _uiState.update { it.copy(carryOverEnabled = enabled) }
    }

    fun onReminderTimeChanged(time: LocalTime?) {
        _uiState.update { it.copy(reminderTime = time) }
    }

    fun saveRoutine() {
        val currentState = _uiState.value
        if (currentState.isLoading || currentState.importingPhoto || currentState.draft != null ||
            currentState.isSaving || currentState.isSaved
        ) return
        val target = currentState.targetValue.trim().replace(',', '.')
        val parsedTargetValue = target.toFloatOrNull()?.takeIf { it.isFinite() && it > 0 }
        val titleError = currentState.title.isBlank()
        val targetError = currentState.valueType == ValueType.NUMERIC && target.isNotEmpty() && parsedTargetValue == null
        val daysError = currentState.recurrenceType == RecurrenceType.DAYS_OF_WEEK && currentState.daysOfWeekBitmask == 0
        val intervalError = currentState.recurrenceType == RecurrenceType.EVERY_N_DAYS &&
            currentState.recurrenceInterval !in 1..365
        if (titleError || targetError || daysError || intervalError) {
            _uiState.update {
                it.copy(titleError = titleError, targetError = targetError,
                    daysOfWeekError = daysError, recurrenceIntervalError = intervalError)
            }
            return
        }

        val dayOfYear = if (currentState.recurrenceType == RecurrenceType.YEARLY) {
            MonthDay.of(currentState.yearMonth, currentState.yearDay)
        } else null

        val routineToSave = Routine(
            id = currentState.original?.id ?: 0,
            createdAt = currentState.original?.createdAt ?: System.currentTimeMillis(),
            isArchived = currentState.original?.isArchived ?: false,
            endDate = currentState.original?.endDate,
            title = currentState.title.trim(),
            icon = currentState.icon,
            banner = currentState.banner,
            description = currentState.description.trim().ifEmpty { null },
            valueType = currentState.valueType,
            targetValue = if (currentState.valueType == ValueType.NUMERIC) parsedTargetValue else null,
            unit = if (currentState.valueType == ValueType.NUMERIC) currentState.unit.trim().ifEmpty { null } else null,
            recurrenceType = currentState.recurrenceType,
            daysOfWeekBitmask = if (currentState.recurrenceType == RecurrenceType.DAYS_OF_WEEK) currentState.daysOfWeekBitmask else 127,
            recurrenceInterval = if (currentState.recurrenceType == RecurrenceType.EVERY_N_DAYS) currentState.recurrenceInterval else 1,
            dayOfMonth = if (currentState.recurrenceType == RecurrenceType.MONTHLY) currentState.dayOfMonth else null,
            dayOfYear = dayOfYear,
            startDate = currentState.startDate,
            carryOverEnabled = currentState.carryOverEnabled,
            reminderTime = currentState.reminderTime
        )

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch(ioDispatcher) {
            val jpeg = currentState.photo?.newJpeg?.takeIf { currentState.banner == RoutineBanner.PHOTO }
            routineRepository.upsertRoutine(routineToSave, jpeg)
            _uiState.update { it.copy(isSaving = false, isSaved = true) }
        }
    }
}
