package com.agusbrunero.routinetracker.features.settings

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.agusbrunero.routinetracker.R

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.agusbrunero.routinetracker.core.datastore.UserPreferences
import com.agusbrunero.routinetracker.core.notifications.ReminderAccess
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class SettingsScreenTest {
    @get:Rule val compose = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun blockedReminderActionIsReachableWithLargeTextInDarkMode() {
        var requested = false
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.8f)) {
                RoutineTrackerTheme(darkTheme = true) {
                    SettingsContent(SettingsUiState(UserPreferences()), "", {}, {}, {}, {}, {},
                        ReminderAccess.CHANNEL, { requested = true }, {})
                }
            }
        }
        compose.onNodeWithText(context.getString(R.string.reminder_channel_settings))
            .performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(requested) }
    }

    @Test fun settingsEmitNameLanguageAndThemeChanges() {
        var saved = false
        val name = mutableStateOf("Agus")
        var language = ""
        var dark: Boolean? = false
        var requested = false
        var enabled = true
        compose.setContent { RoutineTrackerTheme {
            SettingsContent(SettingsUiState(UserPreferences()), name.value, { name.value = it }, { saved = true },
                { language = it }, { dark = it }, {}, ReminderAccess.ALARMS, { requested = true }, { enabled = it })
        } }
        compose.onNodeWithText(context.getString(R.string.settings_name)).performTextReplacement("Ana")
        compose.onNodeWithText(context.getString(R.string.settings_name)).assertTextContains("Ana")
        compose.runOnIdle { assertEquals("Ana", name.value) }
        compose.onNodeWithText(context.getString(R.string.action_save)).assertDoesNotExist()
        compose.onNodeWithContentDescription(context.getString(R.string.action_save)).performClick()
        compose.onNodeWithText(context.getString(R.string.language_spanish)).performClick()
        compose.onNodeWithText(context.getString(R.string.theme_dark)).performScrollTo().performClick()
        compose.runOnIdle {
            assertTrue(saved)
            assertEquals("es", language)
            assertEquals(true, dark)
        }
        compose.onNodeWithText(context.getString(R.string.theme_automatic)).performScrollTo().assertIsSelected().performClick()
        compose.runOnIdle { assertNull(dark) }
        compose.onNodeWithText(context.getString(R.string.reminder_allow_alarms)).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.reminder_channel)).performScrollTo().performClick()
        compose.runOnIdle {
            assertTrue(requested)
            assertFalse(enabled)
        }
    }
}
