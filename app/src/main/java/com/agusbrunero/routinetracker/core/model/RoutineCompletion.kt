package com.agusbrunero.routinetracker.core.model

import java.time.LocalDate

data class RoutineCompletion(
    val id: Long = 0,
    val routineId: Long,
    val date: LocalDate,
    val isCompleted: Boolean,
    val numericValue: Float? = null,
    val ratingValue: RatingLevel? = null,
    val completedAt: Long? = null,
    val isCarriedOver: Boolean = false
)
