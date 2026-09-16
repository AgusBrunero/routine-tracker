package com.agusbrunero.routinetracker.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.agusbrunero.routinetracker.core.database.entity.RoutineCompletionEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface RoutineCompletionDao {

    @Query("SELECT * FROM routine_completions WHERE date = :date")
    fun getCompletionsForDate(date: LocalDate): Flow<List<RoutineCompletionEntity>>

    @Query("SELECT * FROM routine_completions WHERE date = :date")
    suspend fun getCompletionsForDateOneShot(date: LocalDate): List<RoutineCompletionEntity>

    @Query("SELECT * FROM routine_completions WHERE routine_id = :routineId AND date = :date")
    suspend fun getCompletionForRoutineAndDate(routineId: Long, date: LocalDate): RoutineCompletionEntity?

    @Query("SELECT * FROM routine_completions WHERE date BETWEEN :startDate AND :endDate")
    fun getCompletionsForDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<RoutineCompletionEntity>>

    @Query("SELECT * FROM routine_completions WHERE routine_id = :routineId ORDER BY date DESC")
    fun getCompletionHistoryForRoutine(routineId: Long): Flow<List<RoutineCompletionEntity>>

    @Upsert
    suspend fun upsertCompletion(completion: RoutineCompletionEntity): Long

    /** Resolve the natural key inside the transaction, including rapid repeated edits. */
    @Transaction
    suspend fun saveCompletion(completion: RoutineCompletionEntity): Long {
        val existing = getCompletionForRoutineAndDate(completion.routineId, completion.date)
        return upsertCompletion(completion.copy(id = existing?.id ?: 0))
    }

    @Query("DELETE FROM routine_completions WHERE routine_id = :routineId AND date = :date")
    suspend fun deleteCompletion(routineId: Long, date: LocalDate)
}
