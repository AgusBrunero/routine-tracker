package com.agusbrunero.routinetracker.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.agusbrunero.routinetracker.core.database.entity.RoutineEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {

    @Query("SELECT * FROM routines WHERE is_archived = 0 ORDER BY created_at DESC")
    fun getActiveRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines WHERE is_archived = 1 ORDER BY created_at DESC")
    fun getArchivedRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines WHERE id = :id")
    fun getRoutineById(id: Long): Flow<RoutineEntity?>

    @Query("SELECT * FROM routines WHERE id = :id")
    suspend fun getRoutineByIdOneShot(id: Long): RoutineEntity?

    @Query("SELECT * FROM routines WHERE is_archived = 0")
    suspend fun getAllActiveRoutinesOneShot(): List<RoutineEntity>

    @Query("SELECT * FROM routines WHERE is_archived = 0 AND reminder_time IS NOT NULL")
    suspend fun getActiveReminders(): List<RoutineEntity>

    @Upsert
    suspend fun upsertRoutine(routine: RoutineEntity): Long

    @Query("UPDATE routines SET is_archived = 1 WHERE id = :id")
    suspend fun archiveRoutine(id: Long)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteRoutine(id: Long)
}
