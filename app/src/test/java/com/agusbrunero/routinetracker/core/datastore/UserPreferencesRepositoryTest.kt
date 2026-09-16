package com.agusbrunero.routinetracker.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.Assert.*
import java.io.File

class UserPreferencesRepositoryTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun preferencesPersistAcrossStoreRecreation() = runTest {
        val file = File(folder.root, "settings.preferences_pb")
        val firstJob = Job()
        val firstStore = PreferenceDataStoreFactory.create(scope = CoroutineScope(coroutineContext + firstJob), produceFile = { file })
        val repository = UserPreferencesRepository(firstStore)
        assertEquals(UserPreferences(), repository.userPreferencesFlow.first())
        repository.setName("  Agus  ")
        repository.setLanguage("es")
        repository.setUseDarkMode(true)
        repository.setFirstDayOfWeek(7)
        repository.setNotificationsEnabled(false)
        firstJob.cancelAndJoin()
        val secondStore = PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file })
        val restored = UserPreferencesRepository(secondStore).userPreferencesFlow.first()
        assertEquals("Agus", restored.name)
        assertEquals("es", restored.language)
        assertTrue(restored.hasThemePreference)
        assertTrue(restored.useDarkMode)
        assertEquals(7, restored.firstDayOfWeek)
        assertFalse(restored.notificationsEnabled)
    }

    @Test fun automaticThemeClearsOverrideAndPersistsAfterRestart() = runTest {
        val file = File(folder.root, "automatic.preferences_pb")
        val job = Job()
        val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(coroutineContext + job), produceFile = { file })
        val repository = UserPreferencesRepository(store)
        repository.setUseDarkMode(true)
        assertTrue(repository.userPreferencesFlow.first().hasThemePreference)
        repository.setUseDarkMode(null)
        assertFalse(repository.userPreferencesFlow.first().hasThemePreference)
        job.cancelAndJoin()
        val reopened = PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file })
        assertFalse(UserPreferencesRepository(reopened).userPreferencesFlow.first().hasThemePreference)
    }
    @Test fun unsupportedLanguageIsRejectedWithoutChangingPreferences() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope,
            produceFile = { File(folder.root, "settings.preferences_pb") })
        val repository = UserPreferencesRepository(store)
        try {
            repository.setLanguage("unknown")
            fail("Expected unsupported language to be rejected")
        } catch (_: IllegalArgumentException) {
            assertEquals("en", repository.userPreferencesFlow.first().language)
        }
    }
}
