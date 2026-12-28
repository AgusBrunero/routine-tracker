package com.agusbrunero.routinetracker.core.repository

import com.agusbrunero.routinetracker.core.database.dao.RoutineDao
import com.agusbrunero.routinetracker.core.database.entity.toEntity
import com.agusbrunero.routinetracker.core.database.entity.toExternalModel
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.notifications.ReminderScheduler
import com.agusbrunero.routinetracker.core.util.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoutineRepositoryImpl @Inject constructor(
    private val routineDao: RoutineDao,
    private val reminders: ReminderScheduler,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : RoutineRepository {

    override fun getActiveRoutines(): Flow<List<Routine>> {
        return routineDao.getActiveRoutines().map { entities ->
            entities.map { it.toExternalModel() }
        }
    }

    override fun getArchivedRoutines(): Flow<List<Routine>> {
        return routineDao.getArchivedRoutines().map { entities ->
            entities.map { it.toExternalModel() }
        }
    }

    override fun getRoutineById(id: Long): Flow<Routine?> {
        return routineDao.getRoutineById(id).map { entity ->
            entity?.toExternalModel()
        }
    }

    override suspend fun getRoutineByIdOneShot(id: Long): Routine? {
        return withContext(ioDispatcher) {
            routineDao.getRoutineByIdOneShot(id)?.toExternalModel()
        }
    }

    override suspend fun getAllActiveRoutinesOneShot(): List<Routine> {
        return withContext(ioDispatcher) {
            routineDao.getAllActiveRoutinesOneShot().map { it.toExternalModel() }
        }
    }

    override suspend fun getBannerPhoto(id: Long): ByteArray? =
        withContext(ioDispatcher) { routineDao.getBannerPhoto(id) }

    override suspend fun upsertRoutine(routine: Routine, newPhoto: ByteArray?): Long {
        return withContext(ioDispatcher) {
            val id = routineDao.saveRoutine(routine.toEntity(), newPhoto)
            reminders.refresh(changedId = id)
            id
        }
    }

    override suspend fun archiveRoutine(id: Long) {
        withContext(ioDispatcher) {
            routineDao.archiveRoutine(id)
            reminders.refresh(changedId = id)
        }
    }

    override suspend fun deleteRoutine(id: Long) {
        withContext(ioDispatcher) {
            routineDao.deleteRoutine(id)
            reminders.refresh(changedId = id)
        }
    }
}
