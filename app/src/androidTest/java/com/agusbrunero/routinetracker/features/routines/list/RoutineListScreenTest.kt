package com.agusbrunero.routinetracker.features.routines.list

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.agusbrunero.routinetracker.R

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme
import org.junit.Rule
import org.junit.Test

class RoutineListScreenTest {
    @get:Rule val compose = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun swipeLeftOpensArchivedAndSwipeRightReturnsToActive() {
        compose.setContent {
            var tab by remember { mutableStateOf(RoutineListTab.ACTIVE) }
            RoutineTrackerTheme {
                RoutineListContent(RoutineListUiState(selectedTab = tab, isLoading = false),
                    { tab = it }, {}, {}, {}, {})
            }
        }
        compose.onNodeWithText(context.getString(R.string.tab_active)).assertIsSelected()
        compose.onNodeWithTag("routine_list_content").performTouchInput { swipeLeft() }
        compose.onNodeWithText(context.getString(R.string.tab_archived)).assertIsSelected()
        compose.onNodeWithTag("routine_list_content").performTouchInput { swipeLeft() }
        compose.onNodeWithText(context.getString(R.string.tab_archived)).assertIsSelected()
        compose.onNodeWithTag("routine_list_content").performTouchInput { swipeRight() }
        compose.onNodeWithText(context.getString(R.string.tab_active)).assertIsSelected()
        compose.onNodeWithTag("routine_list_content").performTouchInput { swipeRight() }
        compose.onNodeWithText(context.getString(R.string.tab_active)).assertIsSelected()
    }
}
