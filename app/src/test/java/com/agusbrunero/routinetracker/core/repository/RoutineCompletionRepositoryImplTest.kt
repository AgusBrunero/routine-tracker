package com.agusbrunero.routinetracker.core.repository

import app.cash.turbine.test
import com.agusbrunero.routinetracker.core.database.dao.RoutineCompletionDao
import com.agusbrunero.routinetracker.core.database.entity.toEntity
import com.agusbrunero.routinetracker.core.model.RoutineCompletion
import com.agusbrunero.routinetracker.core.notifications.AndroidReminders
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RoutineCompletionRepositoryImplTest {
    private val dao = mockk<RoutineCompletionDao>(relaxed = true)
    private val dispatcher = StandardTestDispatcher()
    private val reminders = mockk<AndroidReminders>(relaxed = true)
    private val repository = RoutineCompletionRepositoryImpl(dao, reminders, dispatcher)
    private val date = LocalDate.of(2026, 9, 10)
    private val entry = RoutineCompletion(routineId = 1, date = date, isCompleted = true)

    @Test fun mapsRangeAndHistoryStreams() = runTest(dispatcher) {
        every { dao.getCompletionsForDateRange(date, date) } returns flowOf(listOf(entry.toEntity()))
        every { dao.getCompletionHistoryForRoutine(1) } returns flowOf(listOf(entry.toEntity()))
        every { dao.getCompletionsForDate(date) } returns flowOf(listOf(entry.toEntity()))
        repository.getCompletionsForDateRange(date, date).test { assertEquals(listOf(entry), awaitItem()); awaitComplete() }
        repository.getCompletionHistoryForRoutine(1).test { assertEquals(listOf(entry), awaitItem()); awaitComplete() }
        repository.getCompletionsForDate(date).test { assertEquals(listOf(entry), awaitItem()); awaitComplete() }
    }
    @Test fun writesThroughAtomicNaturalKeyOperationAndDeletesOriginalDate() = runTest(dispatcher) {
        coEvery { dao.saveCompletion(entry.toEntity()) } returns 7
        assertEquals(7L, repository.upsertCompletion(entry))
        repository.deleteCompletion(1, date)
        coVerify { dao.saveCompletion(entry.toEntity()) }
        coVerify { dao.deleteCompletion(1, date) }
    }
    @Test fun dismissesOnlyCompletedEntriesForToday() = runTest(dispatcher) {
        val today = LocalDate.now()
        repository.upsertCompletion(entry.copy(date = today.minusDays(1)))
        repository.upsertCompletion(entry.copy(date = today, isCompleted = false))
        verify(exactly = 0) { reminders.dismiss(any()) }
        repository.upsertCompletion(entry.copy(date = today))
        verify(exactly = 1) { reminders.dismiss(1) }
    }
    @Test fun mapsOneShotReads() = runTest(dispatcher) {
        coEvery { dao.getCompletionsForDateOneShot(date) } returns listOf(entry.toEntity())
        coEvery { dao.getCompletionForRoutineAndDate(1, date) } returns entry.toEntity()
        assertEquals(listOf(entry), repository.getCompletionsForDateOneShot(date))
        assertEquals(entry, repository.getCompletionForRoutineAndDate(1, date))
    }
}
