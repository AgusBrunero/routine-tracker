package com.agusbrunero.routinetracker.features.routines.list

import app.cash.turbine.test
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.ValueType
import com.agusbrunero.routinetracker.core.repository.RoutineRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoutineListViewModelTest {

    private val routineRepository: RoutineRepository = mockk(relaxed = true)
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModel: RoutineListViewModel

    private val sampleActiveRoutine = Routine(
        id = 1L,
        title = "Morning Run",
        valueType = ValueType.CHECKBOX,
        recurrenceType = RecurrenceType.DAYS_OF_WEEK,
        isArchived = false
    )

    private val sampleArchivedRoutine = Routine(
        id = 2L,
        title = "Read 10 pages",
        valueType = ValueType.NUMERIC,
        recurrenceType = RecurrenceType.DAYS_OF_WEEK,
        isArchived = true
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { routineRepository.getActiveRoutines() } returns flowOf(listOf(sampleActiveRoutine))
        coEvery { routineRepository.getArchivedRoutines() } returns flowOf(listOf(sampleArchivedRoutine))

        viewModel = RoutineListViewModel(routineRepository, testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_emitsActiveAndArchivedRoutines() = runTest(testDispatcher) {
        viewModel.uiState.test {
            val initial = awaitItem()
            val state = if (initial.isLoading) awaitItem() else initial
            assertFalse(state.isLoading)
            assertEquals(1, state.activeRoutines.size)
            assertEquals("Morning Run", state.activeRoutines.first().title)
            assertEquals(1, state.archivedRoutines.size)
            assertEquals("Read 10 pages", state.archivedRoutines.first().title)
            assertEquals(RoutineListTab.ACTIVE, state.selectedTab)
        }
    }

    @Test
    fun selectTab_updatesSelectedTabInState() = runTest(testDispatcher) {
        viewModel.uiState.test {
            val initial = awaitItem()
            val state1 = if (initial.isLoading) awaitItem() else initial
            assertEquals(RoutineListTab.ACTIVE, state1.selectedTab)

            viewModel.selectTab(RoutineListTab.ARCHIVED)
            assertEquals(RoutineListTab.ARCHIVED, awaitItem().selectedTab)
        }
    }

    @Test
    fun archiveRoutine_callsRepositoryArchive() = runTest(testDispatcher) {
        viewModel.archiveRoutine(1L)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { routineRepository.archiveRoutine(1L) }
    }

    @Test
    fun unarchiveRoutine_upsertsRoutineWithIsArchivedFalse() = runTest(testDispatcher) {
        coEvery { routineRepository.getRoutineByIdOneShot(2L) } returns sampleArchivedRoutine

        viewModel.unarchiveRoutine(2L)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { routineRepository.upsertRoutine(sampleArchivedRoutine.copy(isArchived = false)) }
    }

    @Test
    fun deleteRoutine_callsRepositoryDelete() = runTest(testDispatcher) {
        viewModel.deleteRoutine(1L)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { routineRepository.deleteRoutine(1L) }
    }
}
