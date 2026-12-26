package com.agusbrunero.routinetracker

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.LocaleList
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.lifecycleScope
import com.agusbrunero.routinetracker.core.notifications.AndroidReminders
import com.agusbrunero.routinetracker.core.notifications.ReminderAccess
import com.agusbrunero.routinetracker.core.notifications.ReminderScheduler
import com.agusbrunero.routinetracker.features.settings.SettingsViewModel
import com.agusbrunero.routinetracker.navigation.RoutineTrackerNavGraph
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var reminders: AndroidReminders
    @Inject lateinit var scheduler: ReminderScheduler
    private var access by mutableStateOf(ReminderAccess.NOTIFICATIONS)
    private var requestedNotifications = false
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        refreshReminders()
    }

    private fun refreshReminders() {
        access = reminders.access()
        lifecycleScope.launch { scheduler.refresh() }
    }

    private fun requestAccess() {
        val settings = when (access) {
            ReminderAccess.NOTIFICATIONS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !requestedNotifications) {
                    requestedNotifications = true
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    return
                }
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
            ReminderAccess.CHANNEL -> Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, AndroidReminders.CHANNEL)
            ReminderAccess.ALARMS -> Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))
            ReminderAccess.READY, ReminderAccess.PAUSED -> return
        }
        try {
            startActivity(settings)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.reminder_settings_unavailable, Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings: SettingsViewModel = hiltViewModel()
            val state by settings.uiState.collectAsStateWithLifecycle()
            val prefs = state.preferences
            val dark = if (prefs?.hasThemePreference == true) prefs.useDarkMode else isSystemInDarkTheme()
            val baseContext = LocalContext.current
            val baseConfiguration = LocalConfiguration.current
            val configuration = remember(baseConfiguration, prefs?.language) {
                Configuration(baseConfiguration).apply {
                    prefs?.language?.let { setLocales(LocaleList(Locale.forLanguageTag(it))) }
                }
            }
            // Preserve the Activity in the context wrapper chain for Hilt and dialogs.
            val localizedContext = remember(baseContext, configuration) {
                android.view.ContextThemeWrapper(baseContext, R.style.Theme_RoutineTracker).apply {
                    applyOverrideConfiguration(configuration)
                }
            }
            CompositionLocalProvider(LocalContext provides localizedContext, LocalConfiguration provides configuration) {
                RoutineTrackerTheme(darkTheme = dark) {
                    val background = MaterialTheme.colorScheme.background.toArgb()
                    SideEffect {
                        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(background))
                        enableEdgeToEdge(
                            statusBarStyle = if (dark) SystemBarStyle.dark(background) else SystemBarStyle.light(background, background),
                            navigationBarStyle = if (dark) SystemBarStyle.dark(background) else SystemBarStyle.light(background, background)
                        )
                    }
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        if (prefs != null) {
                            LifecycleResumeEffect(prefs.notificationsEnabled, prefs.language) {
                                refreshReminders()
                                onPauseOrDispose {}
                            }
                            RoutineTrackerNavGraph(
                                reminderAccess = if (prefs.notificationsEnabled) access else ReminderAccess.PAUSED,
                                onRequestAccess = ::requestAccess
                            )
                        } else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (state.hasError) Column {
                                Text(stringResource(R.string.settings_error))
                                TextButton(onClick = settings::retryLoad) { Text(stringResource(R.string.agenda_retry)) }
                            } else CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }
}
