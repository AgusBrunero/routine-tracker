package com.agusbrunero.routinetracker.features.routines.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agusbrunero.routinetracker.core.repository.RoutineRepository
import com.agusbrunero.routinetracker.core.util.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RoutineListViewModel @Inject constructor(
    private val routineRepository: RoutineRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(RoutineListTab.ACTIVE)
    private val _userMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<RoutineListUiState> = combine(
        routineRepository.getActiveRoutines(),
        routineRepository.getArchivedRoutines(),
        _selectedTab,
        _userMessage
    ) { active, archived, tab, message ->
        RoutineListUiState(
            activeRoutines = active,
            archivedRoutines = archived,
            selectedTab = tab,
            isLoading = false,
            userMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RoutineListUiState()
    )

    fun selectTab(tab: RoutineListTab) {
        _selectedTab.value = tab
    }

    fun archiveRoutine(id: Long) {
        viewModelScope.launch(ioDispatcher) {
            routineRepository.archiveRoutine(id)
        }
    }

    fun unarchiveRoutine(id: Long) {
        viewModelScope.launch(ioDispatcher) {
            val routine = routineRepository.getRoutineByIdOneShot(id)
            if (routine != null) {
                routineRepository.upsertRoutine(routine.copy(isArchived = false))
            }
        }
    }

    fun deleteRoutine(id: Long) {
        viewModelScope.launch(ioDispatcher) {
            routineRepository.deleteRoutine(id)
        }
    }

    fun userMessageShown() {
        _userMessage.update { null }
    }
}
