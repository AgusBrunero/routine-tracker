package com.agusbrunero.routinetracker.core.repository

import com.agusbrunero.routinetracker.core.model.RoutineCompletion
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface RoutineCompletionRepository {
    fun getCompletionsForDate(date: LocalDate): Flow<List<RoutineCompletion>>
    suspend fun getCompletionsForDateOneShot(date: LocalDate): List<RoutineCompletion>
    suspend fun getCompletionForRoutineAndDate(routineId: Long, date: LocalDate): RoutineCompletion?
    fun getCompletionsForDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<RoutineCompletion>>
    fun getCompletionHistoryForRoutine(routineId: Long): Flow<List<RoutineCompletion>>
    suspend fun upsertCompletion(completion: RoutineCompletion): Long
    suspend fun deleteCompletion(routineId: Long, date: LocalDate)
}
