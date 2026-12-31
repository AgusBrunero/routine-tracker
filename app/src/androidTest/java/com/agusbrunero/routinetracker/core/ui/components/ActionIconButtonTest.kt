package com.agusbrunero.routinetracker.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class ActionIconButtonTest {
    @get:Rule val ui = createComposeRule()

    @Test fun longPressExplainsTheActionWithoutPerformingIt() {
        var clicks = 0
        ui.setContent { RoutineTrackerTheme { ActionIconButton(Icons.Default.Check, "Apply") { clicks++ } } }
        val button = ui.onNodeWithContentDescription("Apply")
        ui.onNodeWithText("Apply").assertDoesNotExist()
        button.performTouchInput { longClick() }
        ui.onNodeWithText("Apply").assertIsDisplayed()
        ui.runOnIdle { assertEquals(0, clicks) }
        ui.mainClock.advanceTimeBy(2_000)
        ui.onNodeWithText("Apply").assertDoesNotExist()
        button.performClick()
        ui.runOnIdle { assertEquals(1, clicks) }
    }

    @Test fun mouseHoverShowsAndDismissesTheTooltip() {
        ui.setContent { RoutineTrackerTheme { ActionIconButton(Icons.Default.Check, "Apply") {} } }
        val button = ui.onNodeWithContentDescription("Apply")
        button.performMouseInput { enter(center) }
        ui.onNodeWithText("Apply").assertIsDisplayed()
        button.performMouseInput { exit() }
        ui.onNodeWithText("Apply").assertDoesNotExist()
    }
}
