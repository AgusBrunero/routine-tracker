package com.agusbrunero.routinetracker.core.repository

import com.agusbrunero.routinetracker.core.database.dao.RoutineDao
import com.agusbrunero.routinetracker.core.database.entity.RoutineEntity
import com.agusbrunero.routinetracker.core.database.entity.toExternalModel
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.ValueType
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class RoutineRepositoryImplTest {

    private val routineDao: RoutineDao = mockk(relaxed = true)
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: RoutineRepositoryImpl

    private val sampleEntity = RoutineEntity(
        id = 1,
        title = "Morning Run",
        description = "5km jog",
        valueType = ValueType.NUMERIC,
        targetValue = 5.0f,
        unit = "km",
        recurrenceType = RecurrenceType.DAILY_CUSTOM,
        daysOfWeekBitmask = 127,
        recurrenceInterval = 1,
        dayOfMonth = null,
        startDate = LocalDate.of(2026, 1, 1),
        endDate = null,
        carryOverEnabled = true,
        reminderTime = null,
        isArchived = false
    )

    @Before
    fun setUp() {
        repository = RoutineRepositoryImpl(routineDao, testDispatcher)
    }

    @Test
    fun getActiveRoutines_emitsMappedDomainModels() = runTest(testDispatcher) {
        coEvery { routineDao.getActiveRoutines() } returns flowOf(listOf(sampleEntity))

        val result = repository.getActiveRoutines().first()

        assertEquals(1, result.size)
        assertEquals(sampleEntity.toExternalModel(), result[0])
    }

    @Test
    fun upsertRoutine_callsDaoUpsert() = runTest(testDispatcher) {
        val routine = sampleEntity.toExternalModel()
        coEvery { routineDao.upsertRoutine(any()) } returns 1L

        val id = repository.upsertRoutine(routine)

        assertEquals(1L, id)
        coVerify(exactly = 1) { routineDao.upsertRoutine(any()) }
    }
}
