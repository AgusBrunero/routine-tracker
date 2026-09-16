package com.agusbrunero.routinetracker.features.settings

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.agusbrunero.routinetracker.core.datastore.UserPreferences
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class SettingsScreenTest {
    @get:Rule val compose = createComposeRule()
    @Test fun settingsEmitNameLanguageAndThemeChanges() {
        var saved = false
        var name = ""
        var language = ""
        var dark: Boolean? = false
        compose.setContent { RoutineTrackerTheme {
            SettingsContent(SettingsUiState(UserPreferences()), "Agus", { name = it }, { saved = true },
                { language = it }, { dark = it }, {})
        } }
        compose.onNodeWithText("Your name").performTextReplacement("Ana")
        compose.runOnIdle { assertEquals("Ana", name) }
        compose.onNodeWithText("Save").assertDoesNotExist()
        compose.onNodeWithContentDescription("Save").performClick()
        compose.onNodeWithText("Español").performClick()
        compose.onNodeWithText("Dark mode").performScrollTo().performClick()
        compose.runOnIdle {
            assertTrue(saved)
            assertEquals("es", language)
            assertEquals(true, dark)
        }
        compose.onNodeWithText("Automatic").performScrollTo().assertIsSelected().performClick()
        compose.runOnIdle { assertNull(dark) }
    }
}
