package com.agusbrunero.routinetracker.features.routines.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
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
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val routineIdArg: Long? = savedStateHandle.get<Long>("routineId")?.takeIf { it > 0 }

    private val _uiState = MutableStateFlow(RoutineEditorUiState())
    val uiState: StateFlow<RoutineEditorUiState> = _uiState.asStateFlow()

    init {
        if (routineIdArg != null && routineIdArg > 0) {
            loadExistingRoutine(routineIdArg)
        }
    }

    private fun loadExistingRoutine(id: Long) {
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch(ioDispatcher) {
            val routine = routineRepository.getRoutineByIdOneShot(id)
            if (routine != null) {
                val (yMonth, yDay) = routine.dayOfYear?.let { md ->
                    Pair(md.monthValue, md.dayOfMonth)
                } ?: Pair(routine.startDate.monthValue, routine.startDate.dayOfMonth)

                _uiState.update {
                    it.copy(
                        routineId = routine.id,
                        title = routine.title,
                        description = routine.description ?: "",
                        valueType = routine.valueType,
                        targetValue = routine.targetValue?.let { valFloat ->
                            if (valFloat % 1f == 0f) valFloat.toInt().toString() else valFloat.toString()
                        } ?: "",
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
                        isEditing = true,
                        isLoading = false
                    )
                }
            } else {
                _uiState.update { it.copy(isLoading = false) }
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
        _uiState.update { it.copy(valueType = valueType) }
    }

    fun onTargetValueChanged(target: String) {
        _uiState.update { it.copy(targetValue = target) }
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
                val maxDay = getMaxDaysForMonth(month)
                val safeDay = if (state.yearDay > maxDay) maxDay else state.yearDay
                state.copy(yearMonth = month, yearDay = safeDay)
            }
        }
    }

    fun onYearDayChanged(day: Int) {
        _uiState.update { state ->
            val maxDay = getMaxDaysForMonth(state.yearMonth)
            if (day in 1..maxDay) {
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
        var hasError = false

        if (currentState.title.blankOrEmpty()) {
            _uiState.update { it.copy(titleError = true) }
            hasError = true
        }

        if (currentState.recurrenceType == RecurrenceType.DAYS_OF_WEEK && currentState.daysOfWeekBitmask == 0) {
            _uiState.update { it.copy(daysOfWeekError = true) }
            hasError = true
        }

        if (currentState.recurrenceType == RecurrenceType.EVERY_N_DAYS && currentState.recurrenceInterval !in 1..365) {
            _uiState.update { it.copy(recurrenceIntervalError = true) }
            hasError = true
        }

        if (hasError) return

        val parsedTargetValue = currentState.targetValue.toFloatOrNull()
        val dayOfYear = if (currentState.recurrenceType == RecurrenceType.YEARLY) {
            val maxDay = getMaxDaysForMonth(currentState.yearMonth)
            val safeDay = if (currentState.yearDay > maxDay) maxDay else currentState.yearDay
            MonthDay.of(currentState.yearMonth, safeDay)
        } else null

        val routineToSave = Routine(
            id = currentState.routineId,
            title = currentState.title.trim(),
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
            routineRepository.upsertRoutine(routineToSave)
            _uiState.update { it.copy(isSaving = false, isSaved = true) }
        }
    }

    private fun getMaxDaysForMonth(month: Int): Int {
        return when (month) {
            2 -> 28 // February capped at 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
    }

    private fun String.blankOrEmpty(): Boolean = this.trim().isEmpty()
}
