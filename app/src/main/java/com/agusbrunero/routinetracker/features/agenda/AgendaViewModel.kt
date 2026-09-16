package com.agusbrunero.routinetracker.features.agenda

import androidx.lifecycle.SavedStateHandle
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agusbrunero.routinetracker.core.model.*
import com.agusbrunero.routinetracker.core.repository.RoutineRepository
import com.agusbrunero.routinetracker.core.repository.RoutineCompletionRepository
import com.agusbrunero.routinetracker.core.util.DefaultDispatcher
import com.agusbrunero.routinetracker.domain.evaluator.CarryOverEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@Immutable
data class AgendaUiState(
    val date: LocalDate = LocalDate.now(),
    val items: List<AgendaItem> = emptyList(),
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val saveFailed: Boolean = false,
    val isSaving: Boolean = false,
    val adjacentItems: Map<LocalDate, List<AgendaItem>> = emptyMap()
) {
    val completedCount: Int get() = items.count { it.isCompleted }
    val progress: Float get() = if (items.isEmpty()) 0f else completedCount.toFloat() / items.size

    fun forDate(pageDate: LocalDate): AgendaUiState = when {
        pageDate == date -> this
        adjacentItems.containsKey(pageDate) -> copy(date = pageDate,
            items = adjacentItems.getValue(pageDate), isLoading = false, loadFailed = false, saveFailed = false)
        else -> AgendaUiState(date = pageDate)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AgendaViewModel @Inject constructor(
    private val routines: RoutineRepository,
    private val completions: RoutineCompletionRepository,
    private val savedStateHandle: SavedStateHandle,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher
) : ViewModel() {
    private val selectedDate = savedStateHandle.getStateFlow("agendaDate", LocalDate.now().toString())
    private val reload = MutableStateFlow(0)
    private val saving = MutableStateFlow(false)
    private val saveFailed = MutableStateFlow(false)

    private val agenda = combine(selectedDate, reload) { date, _ -> LocalDate.parse(date) }
        .flatMapLatest { date ->
            combine(
                routines.getActiveRoutines(),
                completions.getCompletionsForDateRange(
                    date.minusDays(CarryOverEngine.MAX_CARRY_OVER_LOOKBACK_DAYS + 1), date.plusDays(1)
                )
            ) { definitions, logs ->
                val pages = (-1L..1L).associate { offset ->
                    val pageDate = date.plusDays(offset)
                    pageDate to CarryOverEngine.evaluateAgendaForDate(pageDate, definitions, logs)
                }
                AgendaUiState(date, pages.getValue(date), isLoading = false, adjacentItems = pages)
            }.onStart { emit(uiState.value.forDate(date)) }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(AgendaUiState(date, isLoading = false, loadFailed = true))
                }
        }.flowOn(dispatcher)

    val uiState: StateFlow<AgendaUiState> = combine(agenda, saving, saveFailed) { state, busy, failed ->
        state.copy(isSaving = busy, saveFailed = failed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AgendaUiState(LocalDate.parse(selectedDate.value)))

    fun selectDate(date: LocalDate) {
        savedStateHandle["agendaDate"] = date.toString()
        saveFailed.value = false
    }

    fun retry() { reload.value += 1 }
    fun dismissError() { saveFailed.value = false }

    fun setChecked(item: AgendaItem, checked: Boolean) {
        if (item.routine.valueType == ValueType.CHECKBOX) save(item, checked)
    }

    fun setNumeric(item: AgendaItem, value: Float) {
        if (item.routine.valueType != ValueType.NUMERIC || !value.isFinite() || value < 0f) return
        val target = item.routine.targetValue?.takeIf { it.isFinite() && it > 0f }
        save(item, target == null || value >= target, numeric = value)
    }

    fun setRating(item: AgendaItem, rating: RatingLevel) {
        if (item.routine.valueType == ValueType.RATING) save(item, true, rating = rating)
    }

    fun clear(item: AgendaItem) = write(item) {
        completions.deleteCompletion(item.routine.id, item.originalDate ?: item.targetDate)
    }

    private fun save(item: AgendaItem, completed: Boolean, numeric: Float? = null, rating: RatingLevel? = null) = write(item) {
        completions.upsertCompletion(RoutineCompletion(
            routineId = item.routine.id,
            date = item.originalDate ?: item.targetDate,
            isCompleted = completed,
            numericValue = numeric,
            ratingValue = rating,
            completedAt = if (completed) System.currentTimeMillis() else null,
            isCarriedOver = item.isCarriedOver
        ))
    }

    private fun write(item: AgendaItem, operation: suspend () -> Unit) {
        val state = uiState.value
        if (saving.value || state.isLoading || state.loadFailed || item !in state.items) return
        saving.value = true
        saveFailed.value = false
        viewModelScope.launch {
            try {
                operation()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                saveFailed.value = true
            } finally {
                saving.value = false
            }
        }
    }
}
