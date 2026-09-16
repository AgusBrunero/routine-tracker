package com.agusbrunero.routinetracker.features.routines.list

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme
import org.junit.Rule
import org.junit.Test

class RoutineListScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun swipeLeftOpensArchivedAndSwipeRightReturnsToActive() {
        compose.setContent {
            var tab by remember { mutableStateOf(RoutineListTab.ACTIVE) }
            RoutineTrackerTheme {
                RoutineListContent(RoutineListUiState(selectedTab = tab, isLoading = false),
                    { tab = it }, {}, {}, {}, {})
            }
        }
        compose.onNodeWithText("Active").assertIsSelected()
        compose.onNodeWithTag("routine_list_content").performTouchInput { swipeLeft() }
        compose.onNodeWithText("Archived").assertIsSelected()
        compose.onNodeWithTag("routine_list_content").performTouchInput { swipeLeft() }
        compose.onNodeWithText("Archived").assertIsSelected()
        compose.onNodeWithTag("routine_list_content").performTouchInput { swipeRight() }
        compose.onNodeWithText("Active").assertIsSelected()
        compose.onNodeWithTag("routine_list_content").performTouchInput { swipeRight() }
        compose.onNodeWithText("Active").assertIsSelected()
    }
}
