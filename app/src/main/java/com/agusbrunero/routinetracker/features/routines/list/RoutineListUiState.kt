package com.agusbrunero.routinetracker.features.routines.list

import com.agusbrunero.routinetracker.core.model.Routine

enum class RoutineListTab {
    ACTIVE,
    ARCHIVED
}

data class RoutineListUiState(
    val activeRoutines: List<Routine> = emptyList(),
    val archivedRoutines: List<Routine> = emptyList(),
    val selectedTab: RoutineListTab = RoutineListTab.ACTIVE,
    val isLoading: Boolean = true,
    val userMessage: String? = null
)
