package com.agusbrunero.routinetracker.core.notifications

import com.agusbrunero.routinetracker.core.database.dao.RoutineCompletionDao
import com.agusbrunero.routinetracker.core.database.dao.RoutineDao
import com.agusbrunero.routinetracker.core.database.entity.toEntity
import com.agusbrunero.routinetracker.core.datastore.UserPreferences
import com.agusbrunero.routinetracker.core.datastore.UserPreferencesRepository
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.RoutineCompletion
import com.agusbrunero.routinetracker.core.model.ValueType
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ReminderSchedulerTest {
    private val routines = mockk<RoutineDao>()
    private val completions = mockk<RoutineCompletionDao>()
    private val preferences = mockk<UserPreferencesRepository>()
    private val platform = mockk<AndroidReminders>(relaxed = true)
    private val dispatcher = StandardTestDispatcher()
    private val scheduler = ReminderScheduler(routines, completions, preferences, platform, dispatcher)
    private val today = LocalDate.now()
    private val routine = Routine(
        id = 1, title = "Read", valueType = ValueType.CHECKBOX,
        recurrenceType = RecurrenceType.DAYS_OF_WEEK, startDate = today, reminderTime = LocalTime.MIDNIGHT
    )
    private fun midnight(date: LocalDate) = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Before fun setup() {
        every { preferences.userPreferencesFlow } returns flowOf(UserPreferences(language = "es"))
        every { platform.access() } returns ReminderAccess.READY
    }

    @Test fun schedulesOnlyEarliestFutureTimeWithoutPostingOnRecovery() = runTest(dispatcher) {
        val later = routine.copy(id = 2, startDate = today.plusDays(2))
        coEvery { routines.getActiveReminders() } returns listOf(later.toEntity(), routine.toEntity())
        assertTrue(scheduler.refresh())
        verify(exactly = 1) { platform.schedule(midnight(today.plusDays(1))) }
        verify(exactly = 0) { platform.post(any(), any(), any()) }
    }

    @Test fun dispatchesMatchingPendingRoutinesAndRearms() = runTest(dispatcher) {
        val done = routine.copy(id = 2)
        val partial = routine.copy(id = 3, valueType = ValueType.NUMERIC)
        coEvery { routines.getActiveReminders() } returns listOf(routine, done, partial).map { it.toEntity() }
        coEvery { completions.getCompletionForRoutineAndDate(1, today) } returns null
        coEvery { completions.getCompletionForRoutineAndDate(2, today) } returns RoutineCompletion(
            routineId = 2, date = today, isCompleted = true
        ).toEntity()
        coEvery { completions.getCompletionForRoutineAndDate(3, today) } returns RoutineCompletion(
            routineId = 3, date = today, isCompleted = false, numericValue = 2f
        ).toEntity()
        assertTrue(scheduler.refresh(alarmMillis = midnight(today)))
        verify { platform.post(routine, "es", any()) }
        verify { platform.post(partial, "es", any()) }
        verify(exactly = 0) { platform.post(done, any(), any()) }
        verify { platform.schedule(midnight(today.plusDays(1))) }
    }

    @Test fun removalCancelsLastAlarmAndStaleDelivery() = runTest(dispatcher) {
        coEvery { routines.getActiveReminders() } returns emptyList()
        scheduler.refresh(changedId = 1, alarmMillis = midnight(today))
        verify { platform.dismiss(1) }
        verify { platform.schedule(null) }
        verify(exactly = 0) { platform.post(any(), any(), any()) }
    }

    @Test fun blockedOrPausedRemindersClearAlarmsAndNotifications() = runTest(dispatcher) {
        every { platform.access() } returns ReminderAccess.ALARMS
        scheduler.refresh()
        every { platform.access() } returns ReminderAccess.READY
        every { preferences.userPreferencesFlow } returns flowOf(UserPreferences(notificationsEnabled = false))
        scheduler.refresh()
        verify(exactly = 2) { platform.schedule(null) }
        verify(exactly = 2) { platform.dismissAll() }
        coVerify(exactly = 0) { routines.getActiveReminders() }
    }
}
