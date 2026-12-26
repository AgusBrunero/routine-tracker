package com.agusbrunero.routinetracker.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agusbrunero.routinetracker.core.datastore.UserPreferences
import com.agusbrunero.routinetracker.core.datastore.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val preferences: UserPreferences? = null,
    val isSaving: Boolean = false,
    val hasError: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(private val repository: UserPreferencesRepository) : ViewModel() {
    private val saving = MutableStateFlow(false)
    private val error = MutableStateFlow(false)
    private val retry = MutableStateFlow(0)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val preferences = retry.flatMapLatest {
        repository.userPreferencesFlow.map<UserPreferences, UserPreferences?> { it }
            .catch { cause ->
                if (cause is CancellationException) throw cause
                error.value = true
                emit(null)
            }
    }
    val uiState = combine(preferences, saving, error) { prefs, busy, failed ->
        SettingsUiState(prefs, busy, failed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setName(name: String) = save { repository.setName(name) }
    fun setLanguage(language: String) = save { repository.setLanguage(language) }
    fun setDarkMode(dark: Boolean?) = save { repository.setUseDarkMode(dark) }
    fun setNotificationsEnabled(enabled: Boolean) = save { repository.setNotificationsEnabled(enabled) }
    fun retryLoad() { error.value = false; retry.value += 1 }

    private fun save(action: suspend () -> Unit) {
        if (saving.value) return
        saving.value = true
        error.value = false
        viewModelScope.launch {
            try { action() }
            catch (cause: CancellationException) { throw cause }
            catch (_: Exception) { error.value = true }
            finally { saving.value = false }
        }
    }
}
