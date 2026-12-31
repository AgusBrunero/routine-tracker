package com.agusbrunero.routinetracker.features.routines.editor

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.RoutineBanner
import com.agusbrunero.routinetracker.core.model.RoutineIcon
import com.agusbrunero.routinetracker.core.model.ValueType
import com.agusbrunero.routinetracker.core.repository.RoutineRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalTime
import java.time.MonthDay

@OptIn(ExperimentalCoroutinesApi::class)
class RoutineEditorViewModelTest {

    private val routineRepository: RoutineRepository = mockk(relaxed = true)
    private val testDispatcher = StandardTestDispatcher()

    private val existingRoutine = Routine(
        id = 42L,
        title = "Evening Meditation",
        description = "15 mins relaxation",
        valueType = ValueType.NUMERIC,
        targetValue = 15f,
        unit = "mins",
        recurrenceType = RecurrenceType.DAYS_OF_WEEK,
        daysOfWeekBitmask = 127,
        carryOverEnabled = true,
        reminderTime = LocalTime.of(21, 0)
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun pickingIsProvisionalAndAnEncodingFailureKeepsThePreviousBanner() = runTest(testDispatcher) {
        val images = mockk<BannerImages>()
        val draft = mockk<BannerDraft>()
        val crop = BannerCrop(600, 900)
        coEvery { images.fromPicker(any()) } returns draft
        coEvery { images.render(draft, crop) } returns null
        val vm = RoutineEditorViewModel(routineRepository, SavedStateHandle(), images, testDispatcher)
        vm.onTitleChanged("Park")
        vm.onBannerChanged(RoutineBanner.PARK_RIDE)
        vm.onPhotoPicked(mockk())
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(draft, vm.uiState.value.draft)
        vm.saveRoutine()
        vm.applyCrop(crop)
        vm.applyCrop(crop)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 0) { routineRepository.upsertRoutine(any()) }
        coVerify(exactly = 1) { images.render(draft, crop) }
        assertEquals(RoutineBanner.PARK_RIDE, vm.uiState.value.banner)
        assertNull(vm.uiState.value.draft)
        assertTrue(vm.uiState.value.photoError)
        assertFalse(vm.uiState.value.importingPhoto)
    }

    @Test
    fun editsKeepOrResetAppearance() = runTest(testDispatcher) {
        val ride = existingRoutine.copy(icon = RoutineIcon.BIKE, banner = RoutineBanner.PARK_RIDE)
        coEvery { routineRepository.getRoutineByIdOneShot(42L) } returns ride
        val vm = RoutineEditorViewModel(routineRepository, SavedStateHandle(mapOf("routineId" to 42L)), mockk(), testDispatcher)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(RoutineIcon.BIKE, vm.uiState.value.icon)
        assertEquals(RoutineBanner.PARK_RIDE, vm.uiState.value.banner)
        vm.onBannerChanged(RoutineBanner.BLUE)
        vm.onIconChanged(null)
        vm.saveRoutine()
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { routineRepository.upsertRoutine(existingRoutine) }
    }

    @Test
    fun init_createNewRoutine_hasDefaultState() = runTest(testDispatcher) {
        val savedStateHandle = SavedStateHandle()
        val viewModel = RoutineEditorViewModel(routineRepository, savedStateHandle, mockk(), testDispatcher)

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isEditing)
            assertEquals("", state.title)
            assertEquals(ValueType.CHECKBOX, state.valueType)
            assertEquals(RecurrenceType.DAYS_OF_WEEK, state.recurrenceType)
            assertEquals(127, state.daysOfWeekBitmask)
        }
    }

    @Test
    fun init_editExistingRoutine_loadsRoutineData() = runTest(testDispatcher) {
        coEvery { routineRepository.getRoutineByIdOneShot(42L) } returns existingRoutine
        val savedStateHandle = SavedStateHandle(mapOf("routineId" to 42L))

        val viewModel = RoutineEditorViewModel(routineRepository, savedStateHandle, mockk(), testDispatcher)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.isEditing)
            assertEquals("Evening Meditation", state.title)
            assertEquals("15 mins relaxation", state.description)
            assertEquals(ValueType.NUMERIC, state.valueType)
            assertEquals("15", state.targetValue)
            assertEquals("mins", state.unit)
            assertTrue(state.carryOverEnabled)
            assertEquals(LocalTime.of(21, 0), state.reminderTime)
        }
    }

    @Test
    fun saveRoutine_emptyTitle_setsTitleErrorAndDoesNotSave() = runTest(testDispatcher) {
        val savedStateHandle = SavedStateHandle()
        val viewModel = RoutineEditorViewModel(routineRepository, savedStateHandle, mockk(), testDispatcher)

        viewModel.saveRoutine()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.titleError)
            assertFalse(state.isSaved)
        }
        coVerify(exactly = 0) { routineRepository.upsertRoutine(any()) }
    }

    @Test
    fun saveRoutine_everyNDays_invalidInterval_setsError() = runTest(testDispatcher) {
        val savedStateHandle = SavedStateHandle()
        val viewModel = RoutineEditorViewModel(routineRepository, savedStateHandle, mockk(), testDispatcher)

        viewModel.onTitleChanged("Water plants")
        viewModel.onRecurrenceTypeChanged(RecurrenceType.EVERY_N_DAYS)
        viewModel.onRecurrenceIntervalChanged(0) // Invalid

        viewModel.saveRoutine()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.recurrenceIntervalError)
            assertFalse(state.isSaved)
        }
        coVerify(exactly = 0) { routineRepository.upsertRoutine(any()) }
    }

    @Test
    fun saveRoutine_validInput_savesRoutineAndSetsIsSavedTrue() = runTest(testDispatcher) {
        coEvery { routineRepository.upsertRoutine(any()) } returns 100L
        val savedStateHandle = SavedStateHandle()
        val viewModel = RoutineEditorViewModel(routineRepository, savedStateHandle, mockk(), testDispatcher)

        viewModel.onTitleChanged("Drink Water")
        viewModel.onValueTypeChanged(ValueType.NUMERIC)
        viewModel.onTargetValueChanged("2.5")
        viewModel.onUnitChanged("L")
        viewModel.onCarryOverToggled(true)

        viewModel.saveRoutine()
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.isSaved)
        }

        coVerify(exactly = 1) {
            routineRepository.upsertRoutine(
                match {
                    it.title == "Drink Water" &&
                    it.valueType == ValueType.NUMERIC &&
                    it.targetValue == 2.5f &&
                    it.unit == "L" &&
                    it.carryOverEnabled
                }
            )
        }
    }

    @Test
    fun editingReminderKeepsArchivedStateDatesAndCreationOrder() = runTest(testDispatcher) {
        val archived = existingRoutine.copy(
            isArchived = true, createdAt = 1234, endDate = existingRoutine.startDate.plusDays(4)
        )
        coEvery { routineRepository.getRoutineByIdOneShot(42L) } returns archived
        val vm = RoutineEditorViewModel(routineRepository, SavedStateHandle(mapOf("routineId" to 42L)), mockk(), testDispatcher)
        testDispatcher.scheduler.advanceUntilIdle()
        vm.onReminderTimeChanged(LocalTime.NOON)
        vm.saveRoutine()
        vm.saveRoutine()
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 1) { routineRepository.upsertRoutine(archived.copy(reminderTime = LocalTime.NOON)) }
    }

    @Test
    fun validatesDecimalTargetAndAcceptsComma() = runTest(testDispatcher) {
        val vm = RoutineEditorViewModel(routineRepository, SavedStateHandle(), mockk(), testDispatcher)
        vm.onTitleChanged("Water")
        vm.onValueTypeChanged(ValueType.NUMERIC)
        for (invalid in listOf("-1", "0", "NaN", "Infinity", "1,2,3")) {
            vm.onTargetValueChanged(invalid)
            vm.saveRoutine()
            assertTrue(vm.uiState.value.targetError)
        }
        vm.onTargetValueChanged("2,5")
        vm.saveRoutine()
        testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(vm.uiState.value.targetError)
        coVerify(exactly = 1) { routineRepository.upsertRoutine(match { it.targetValue == 2.5f }) }
    }

    @Test
    fun yearlyEditorAllowsLeapDayAndClampsLargerDays() = runTest(testDispatcher) {
        val vm = RoutineEditorViewModel(routineRepository, SavedStateHandle(), mockk(), testDispatcher)
        vm.onTitleChanged("Leap day")
        vm.onRecurrenceTypeChanged(RecurrenceType.YEARLY)
        vm.onYearDayChanged(31)
        vm.onYearMonthChanged(2)
        vm.saveRoutine()
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { routineRepository.upsertRoutine(match { it.dayOfYear == MonthDay.of(2, 29) }) }
    }

    @Test
    fun saveRoutine_yearlyType_setsDayOfYear() = runTest(testDispatcher) {
        coEvery { routineRepository.upsertRoutine(any()) } returns 101L
        val savedStateHandle = SavedStateHandle()
        val viewModel = RoutineEditorViewModel(routineRepository, savedStateHandle, mockk(), testDispatcher)

        viewModel.onTitleChanged("Anniversary")
        viewModel.onRecurrenceTypeChanged(RecurrenceType.YEARLY)
        viewModel.onYearMonthChanged(8)
        viewModel.onYearDayChanged(15)

        viewModel.saveRoutine()
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) {
            routineRepository.upsertRoutine(
                match {
                    it.title == "Anniversary" &&
                    it.recurrenceType == RecurrenceType.YEARLY &&
                    it.dayOfYear == MonthDay.of(8, 15)
                }
            )
        }
    }
}
