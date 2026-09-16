package com.agusbrunero.routinetracker

import android.content.res.Configuration
import android.os.Bundle
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import com.agusbrunero.routinetracker.features.settings.SettingsViewModel
import com.agusbrunero.routinetracker.navigation.RoutineTrackerNavGraph
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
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
                        if (prefs != null) RoutineTrackerNavGraph()
                        else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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
