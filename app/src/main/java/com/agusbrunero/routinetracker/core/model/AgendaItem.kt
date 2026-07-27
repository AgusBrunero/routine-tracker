package com.agusbrunero.routinetracker.core.model

import java.time.LocalDate

data class AgendaItem(
    val routine: Routine,
    val completion: RoutineCompletion?,
    val targetDate: LocalDate,
    val isCarriedOver: Boolean = false,
    val originalDate: LocalDate? = null
) {
    val isCompleted: Boolean
        get() = completion?.isCompleted == true
}
