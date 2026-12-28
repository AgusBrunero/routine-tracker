package com.agusbrunero.routinetracker.core.repository

import com.agusbrunero.routinetracker.core.model.Routine
import kotlinx.coroutines.flow.Flow

interface RoutineRepository {
    fun getActiveRoutines(): Flow<List<Routine>>
    fun getArchivedRoutines(): Flow<List<Routine>>
    fun getRoutineById(id: Long): Flow<Routine?>
    suspend fun getRoutineByIdOneShot(id: Long): Routine?
    suspend fun getAllActiveRoutinesOneShot(): List<Routine>
    suspend fun getBannerPhoto(id: Long): ByteArray?
    suspend fun upsertRoutine(routine: Routine, newPhoto: ByteArray? = null): Long
    suspend fun archiveRoutine(id: Long)
    suspend fun deleteRoutine(id: Long)
}
