package com.agusbrunero.routinetracker.features.agenda

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.agusbrunero.routinetracker.core.model.*
import com.agusbrunero.routinetracker.core.repository.*
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class AgendaViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val routines = mockk<RoutineRepository>()
    private val completions = mockk<RoutineCompletionRepository>(relaxed = true)
    private val date = LocalDate.of(2026, 9, 10)
    private val routine = Routine(id = 1, title = "Read", valueType = ValueType.CHECKBOX,
        recurrenceType = RecurrenceType.DAYS_OF_WEEK, startDate = date.minusDays(1), carryOverEnabled = true)
    private val definitions = MutableStateFlow(listOf(routine))
    private val logs = MutableStateFlow<List<RoutineCompletion>>(emptyList())
    private fun viewModel() = AgendaViewModel(routines, completions,
        SavedStateHandle(mapOf("agendaDate" to date.toString())), dispatcher)

    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        every { routines.getActiveRoutines() } returns definitions
        every { completions.getCompletionsForDateRange(any(), any()) } answers {
            val start = firstArg<LocalDate>()
            val end = secondArg<LocalDate>()
            logs.map { values -> values.filter { it.date >= start && it.date <= end } }
        }
        coEvery { completions.upsertCompletion(any()) } coAnswers {
            val entry = firstArg<RoutineCompletion>()
            logs.value = logs.value.filterNot { it.routineId == entry.routineId && it.date == entry.date } + entry
            1L
        }
        coEvery { completions.deleteCompletion(any(), any()) } coAnswers {
            val id = firstArg<Long>()
            val day = secondArg<LocalDate>()
            logs.value = logs.value.filterNot { it.routineId == id && it.date == day }
        }
    }
    @After fun cleanup() { Dispatchers.resetMain() }

    @Test fun neighboringPagesHaveTheirOwnCompletionsAndRefreshFromRoom() = runTest(dispatcher) {
        definitions.value = listOf(routine.copy(carryOverEnabled = false))
        logs.value = listOf(RoutineCompletion(routineId = 1, date = date.plusDays(1), isCompleted = true))
        val vm = viewModel()
        vm.uiState.test {
            awaitItem()
            val loaded = awaitItem()
            assertEquals(setOf(date.minusDays(1), date, date.plusDays(1)), loaded.adjacentItems.keys)
            assertFalse(loaded.forDate(date.minusDays(1)).items.single().isCompleted)
            assertFalse(loaded.items.single().isCompleted)
            assertTrue(loaded.forDate(date.plusDays(1)).items.single().isCompleted)
            assertTrue(loaded.forDate(date.plusDays(2)).isLoading)
            logs.value = emptyList()
            advanceUntilIdle()
            assertFalse(expectMostRecentItem().forDate(date.plusDays(1)).items.single().isCompleted)
            vm.selectDate(date.plusDays(1))
            advanceUntilIdle()
            val selected = expectMostRecentItem()
            assertEquals(date.plusDays(1), selected.date)
            assertFalse(selected.isLoading)
            assertEquals(date.plusDays(1), selected.items.single().targetDate)
        }
    }

    @Test fun previousPageLookbackIncludesItsOldestCompletion() = runTest(dispatcher) {
        val originalDate = date.minusDays(31)
        definitions.value = listOf(routine.copy(recurrenceType = RecurrenceType.ONE_TIME, startDate = originalDate))
        logs.value = listOf(RoutineCompletion(routineId = 1, date = originalDate, isCompleted = true))
        val vm = viewModel()
        vm.uiState.test {
            awaitItem()
            assertTrue(awaitItem().forDate(date.minusDays(1)).items.isEmpty())
        }
    }
    @Test fun carryOverWritesOriginalDateAndDisappearsWithoutCompletingToday() = runTest(dispatcher) {
        val vm = viewModel()
        vm.uiState.test {
            awaitItem()
            val loaded = awaitItem()
            assertEquals(2, loaded.items.size)
            vm.setChecked(loaded.items.single { it.isCarriedOver }, true)
            advanceUntilIdle()
            val updated = expectMostRecentItem()
            assertEquals(1, updated.items.size)
            assertFalse(updated.items.single().isCompleted)
            assertEquals(date.minusDays(1), logs.value.single().date)
            assertTrue(logs.value.single().isCarriedOver)
        }
    }

    @Test fun dateChangesAndRoutineChangesRecomputeAgenda() = runTest(dispatcher) {
        val vm = viewModel()
        vm.uiState.test {
            awaitItem(); awaitItem()
            vm.selectDate(date.minusDays(2))
            advanceUntilIdle()
            assertTrue(expectMostRecentItem().items.isEmpty())
            vm.selectDate(date)
            advanceUntilIdle()
            assertEquals(2, expectMostRecentItem().items.size)
            definitions.value = emptyList()
            advanceUntilIdle()
            assertTrue(expectMostRecentItem().items.isEmpty())
        }
    }

    @Test fun numericPartialTargetAndClear() = runTest(dispatcher) {
        definitions.value = listOf(routine.copy(valueType = ValueType.NUMERIC, targetValue = 10f, carryOverEnabled = false))
        val vm = viewModel()
        vm.uiState.test {
            awaitItem()
            val item = awaitItem().items.single()
            vm.setNumeric(item, 4f)
            advanceUntilIdle()
            val partial = expectMostRecentItem()
            assertEquals(4f, partial.items.single().completion?.numericValue)
            assertEquals(0, partial.completedCount)
            vm.setNumeric(partial.items.single(), 10f)
            advanceUntilIdle()
            val completed = expectMostRecentItem()
            assertEquals(1f, completed.progress)
            vm.clear(completed.items.single())
            advanceUntilIdle()
            assertNull(expectMostRecentItem().items.single().completion)
        }
    }

    @Test fun invalidNumericValuesNeverWrite() = runTest(dispatcher) {
        definitions.value = listOf(routine.copy(valueType = ValueType.NUMERIC))
        val vm = viewModel()
        vm.uiState.test {
            awaitItem()
            val item = awaitItem().items.first()
            listOf(-1f, Float.NaN, Float.POSITIVE_INFINITY).forEach { vm.setNumeric(item, it) }
            advanceUntilIdle()
            coVerify(exactly = 0) { completions.upsertCompletion(any()) }
        }
    }

    @Test fun ratingCanBeChangedAndCheckboxCanBeUnchecked() = runTest(dispatcher) {
        definitions.value = listOf(routine.copy(valueType = ValueType.RATING, carryOverEnabled = false))
        val vm = viewModel()
        vm.uiState.test {
            awaitItem()
            vm.setRating(awaitItem().items.single(), RatingLevel.GREAT)
            advanceUntilIdle()
            vm.setRating(expectMostRecentItem().items.single(), RatingLevel.BAD)
            advanceUntilIdle()
            assertEquals(RatingLevel.BAD, expectMostRecentItem().items.single().completion?.ratingValue)
            definitions.value = listOf(routine.copy(carryOverEnabled = false))
            advanceUntilIdle()
            vm.setChecked(expectMostRecentItem().items.single(), false)
            advanceUntilIdle()
            assertFalse(expectMostRecentItem().items.single().isCompleted)
        }
    }

    @Test fun writeFailureKeepsRoomStateAndAllowsRetry() = runTest(dispatcher) {
        coEvery { completions.upsertCompletion(any()) } throws IllegalStateException("disk")
        val vm = viewModel()
        vm.uiState.test {
            awaitItem()
            val item = awaitItem().items.first()
            vm.setChecked(item, true)
            advanceUntilIdle()
            val failed = expectMostRecentItem()
            assertTrue(failed.saveFailed)
            assertFalse(failed.isSaving)
            assertFalse(failed.items.first().isCompleted)
            vm.setChecked(item, true)
            advanceUntilIdle()
            coVerify(exactly = 2) { completions.upsertCompletion(any()) }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test fun loadFailureCanRetry() = runTest(dispatcher) {
        every { routines.getActiveRoutines() } returns flow { throw IllegalStateException("disk") }
        val vm = viewModel()
        vm.uiState.test {
            awaitItem()
            assertTrue(awaitItem().loadFailed)
            every { routines.getActiveRoutines() } returns definitions
            vm.retry()
            advanceUntilIdle()
            assertEquals(2, expectMostRecentItem().items.size)
        }
    }
}
