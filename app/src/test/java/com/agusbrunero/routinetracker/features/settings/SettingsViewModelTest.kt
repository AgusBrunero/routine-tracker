package com.agusbrunero.routinetracker.features.settings

import app.cash.turbine.test
import com.agusbrunero.routinetracker.core.datastore.UserPreferences
import com.agusbrunero.routinetracker.core.datastore.UserPreferencesRepository
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = mockk<UserPreferencesRepository>()
    private val preferences = MutableStateFlow(UserPreferences())
    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        every { repository.userPreferencesFlow } returns preferences
        coEvery { repository.setName(any()) } coAnswers { preferences.value = preferences.value.copy(name = firstArg()) }
        coEvery { repository.setLanguage(any()) } coAnswers { preferences.value = preferences.value.copy(language = firstArg()) }
        coEvery { repository.setNotificationsEnabled(any()) } coAnswers {
            preferences.value = preferences.value.copy(notificationsEnabled = firstArg())
        }
        coEvery { repository.setUseDarkMode(any()) } coAnswers {
            val selection = firstArg<Boolean?>()
            preferences.value = preferences.value.copy(useDarkMode = selection ?: false, hasThemePreference = selection != null)
        }
    }
    @After fun cleanup() { Dispatchers.resetMain() }

    @Test fun savedPreferencesAreObservedAndEditsUseRepository() = runTest(dispatcher) {
        val vm = SettingsViewModel(repository)
        vm.uiState.test {
            awaitItem()
            assertEquals(UserPreferences(), awaitItem().preferences)
            vm.setName("Agus")
            advanceUntilIdle()
            assertEquals("Agus", expectMostRecentItem().preferences?.name)
            vm.setLanguage("es")
            advanceUntilIdle()
            assertEquals("es", expectMostRecentItem().preferences?.language)
            vm.setDarkMode(true)
            advanceUntilIdle()
            assertTrue(requireNotNull(expectMostRecentItem().preferences).useDarkMode)
            vm.setDarkMode(null)
            advanceUntilIdle()
            assertFalse(requireNotNull(expectMostRecentItem().preferences).hasThemePreference)
            coVerify { repository.setUseDarkMode(null) }
            vm.setNotificationsEnabled(false)
            advanceUntilIdle()
            assertFalse(requireNotNull(expectMostRecentItem().preferences).notificationsEnabled)
        }
    }
    @Test fun failedSaveKeepsStoredPreferencesAndCanRetry() = runTest(dispatcher) {
        coEvery { repository.setLanguage(any()) } throws IllegalStateException("disk")
        val vm = SettingsViewModel(repository)
        vm.uiState.test {
            awaitItem(); awaitItem()
            vm.setLanguage("es")
            advanceUntilIdle()
            val failed = expectMostRecentItem()
            assertTrue(failed.hasError)
            assertFalse(failed.isSaving)
            assertEquals("en", failed.preferences?.language)
            coEvery { repository.setLanguage("es") } coAnswers { preferences.value = preferences.value.copy(language = "es") }
            vm.setLanguage("es")
            advanceUntilIdle()
            val saved = expectMostRecentItem()
            assertFalse(saved.hasError)
            assertEquals("es", saved.preferences?.language)
        }
    }
    @Test fun failedLoadCanRetry() = runTest(dispatcher) {
        every { repository.userPreferencesFlow } returns flow { throw IllegalStateException("disk") }
        val vm = SettingsViewModel(repository)
        vm.uiState.test {
            awaitItem()
            assertTrue(awaitItem().hasError)
            every { repository.userPreferencesFlow } returns preferences
            vm.retryLoad()
            advanceUntilIdle()
            assertEquals(UserPreferences(), expectMostRecentItem().preferences)
        }
    }
}
