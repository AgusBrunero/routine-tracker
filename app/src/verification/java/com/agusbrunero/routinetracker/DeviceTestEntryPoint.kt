package com.agusbrunero.routinetracker

import com.agusbrunero.routinetracker.core.datastore.UserPreferencesRepository
import com.agusbrunero.routinetracker.core.notifications.AndroidReminders
import com.agusbrunero.routinetracker.core.notifications.ReminderScheduler
import com.agusbrunero.routinetracker.core.repository.RoutineCompletionRepository
import com.agusbrunero.routinetracker.core.repository.RoutineRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Only packaged in the isolated test build. Tests use the same Room and DataStore instances as the UI. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface DeviceTestEntryPoint {
    fun routines(): RoutineRepository
    fun completions(): RoutineCompletionRepository
    fun preferences(): UserPreferencesRepository
    fun scheduler(): ReminderScheduler
    fun reminders(): AndroidReminders
}
