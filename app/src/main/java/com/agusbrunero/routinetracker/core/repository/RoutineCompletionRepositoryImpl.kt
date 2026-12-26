package com.agusbrunero.routinetracker.core.repository

import com.agusbrunero.routinetracker.core.database.dao.RoutineCompletionDao
import com.agusbrunero.routinetracker.core.database.entity.toEntity
import com.agusbrunero.routinetracker.core.database.entity.toExternalModel
import com.agusbrunero.routinetracker.core.model.RoutineCompletion
import com.agusbrunero.routinetracker.core.notifications.AndroidReminders
import com.agusbrunero.routinetracker.core.util.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoutineCompletionRepositoryImpl @Inject constructor(
    private val completionDao: RoutineCompletionDao,
    private val reminders: AndroidReminders,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : RoutineCompletionRepository {

    override fun getCompletionsForDate(date: LocalDate): Flow<List<RoutineCompletion>> {
        return completionDao.getCompletionsForDate(date).map { entities ->
            entities.map { it.toExternalModel() }
        }
    }

    override suspend fun getCompletionsForDateOneShot(date: LocalDate): List<RoutineCompletion> {
        return withContext(ioDispatcher) {
            completionDao.getCompletionsForDateOneShot(date).map { it.toExternalModel() }
        }
    }

    override suspend fun getCompletionForRoutineAndDate(
        routineId: Long,
        date: LocalDate
    ): RoutineCompletion? {
        return withContext(ioDispatcher) {
            completionDao.getCompletionForRoutineAndDate(routineId, date)?.toExternalModel()
        }
    }

    override fun getCompletionsForDateRange(
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<RoutineCompletion>> {
        return completionDao.getCompletionsForDateRange(startDate, endDate).map { entities ->
            entities.map { it.toExternalModel() }
        }
    }

    override fun getCompletionHistoryForRoutine(routineId: Long): Flow<List<RoutineCompletion>> {
        return completionDao.getCompletionHistoryForRoutine(routineId).map { entities ->
            entities.map { it.toExternalModel() }
        }
    }

    override suspend fun upsertCompletion(completion: RoutineCompletion): Long {
        return withContext(ioDispatcher) {
            val result = completionDao.saveCompletion(completion.toEntity())
            if (completion.isCompleted && completion.date == LocalDate.now()) {
                reminders.dismiss(completion.routineId)
            }
            result
        }
    }

    override suspend fun deleteCompletion(routineId: Long, date: LocalDate) {
        withContext(ioDispatcher) {
            completionDao.deleteCompletion(routineId, date)
        }
    }
}
