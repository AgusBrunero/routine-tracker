package com.agusbrunero.routinetracker.features.settings

import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agusbrunero.routinetracker.R
import com.agusbrunero.routinetracker.core.ui.components.ActionIconButton
import com.agusbrunero.routinetracker.core.datastore.UserPreferences
import com.agusbrunero.routinetracker.core.notifications.ReminderAccess
import com.agusbrunero.routinetracker.core.ui.components.ReminderStatus
import com.agusbrunero.routinetracker.core.ui.Dimensions
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme

@Composable
fun SettingsScreen(reminderAccess: ReminderAccess, onRequestAccess: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var name by rememberSaveable(state.preferences?.name) { mutableStateOf(state.preferences?.name.orEmpty()) }
    SettingsContent(state, name, { name = it }, { viewModel.setName(name) },
        viewModel::setLanguage, viewModel::setDarkMode, viewModel::retryLoad,
        reminderAccess, onRequestAccess, viewModel::setNotificationsEnabled)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsContent(state: SettingsUiState, name: String, onNameChange: (String) -> Unit,
    onSaveName: () -> Unit, onLanguage: (String) -> Unit, onTheme: (Boolean?) -> Unit, onRetry: () -> Unit,
    reminderAccess: ReminderAccess, onRequestAccess: () -> Unit, onRemindersEnabled: (Boolean) -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.settings_title)) },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                scrolledContainerColor = MaterialTheme.colorScheme.background)) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
            .padding(Dimensions.medium), verticalArrangement = Arrangement.spacedBy(Dimensions.medium)) {
            if (state.hasError) {
                Text(stringResource(R.string.settings_error), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onRetry) { Text(stringResource(R.string.agenda_retry)) }
            }
            val prefs = state.preferences
            if (prefs == null) {
                if (!state.hasError) CircularProgressIndicator()
            } else {
                OutlinedTextField(value = name, onValueChange = onNameChange, modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.settings_name)) }, singleLine = true, enabled = !state.isSaving,
                    trailingIcon = {
                        ActionIconButton(Icons.Default.Check, stringResource(R.string.action_save),
                            enabled = !state.isSaving && name.trim() != prefs.name, onClick = onSaveName)
                    })
                Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimensions.small)) {
                    FilterChip(selected = prefs.language == "en", onClick = { onLanguage("en") }, enabled = !state.isSaving,
                        label = { Text(stringResource(R.string.language_english)) })
                    FilterChip(selected = prefs.language == "es", onClick = { onLanguage("es") }, enabled = !state.isSaving,
                        label = { Text(stringResource(R.string.language_spanish)) })
                }
                Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium)
                val dark = prefs.useDarkMode
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimensions.small)) {
                    FilterChip(selected = !prefs.hasThemePreference, onClick = { onTheme(null) }, enabled = !state.isSaving,
                        label = { Text(stringResource(R.string.theme_automatic)) })
                    FilterChip(selected = prefs.hasThemePreference && !dark, onClick = { onTheme(false) }, enabled = !state.isSaving,
                        label = { Text(stringResource(R.string.theme_light)) })
                    FilterChip(selected = prefs.hasThemePreference && dark, onClick = { onTheme(true) }, enabled = !state.isSaving,
                        label = { Text(stringResource(R.string.theme_dark)) })
                }
                Row(
                    modifier = Modifier.fillMaxWidth().toggleable(
                        value = prefs.notificationsEnabled,
                        role = Role.Switch,
                        enabled = !state.isSaving,
                        onValueChange = onRemindersEnabled
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.reminder_channel), modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium)
                    Switch(checked = prefs.notificationsEnabled, onCheckedChange = null, enabled = !state.isSaving)
                }
                if (prefs.notificationsEnabled) ReminderStatus(reminderAccess, onRequestAccess)
            }
        }
    }
}

@Preview(showBackground = true)
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun SettingsPreview() { RoutineTrackerTheme {
    SettingsContent(SettingsUiState(UserPreferences()), "", {}, {}, {}, {}, {}, ReminderAccess.READY, {}, {})
} }
