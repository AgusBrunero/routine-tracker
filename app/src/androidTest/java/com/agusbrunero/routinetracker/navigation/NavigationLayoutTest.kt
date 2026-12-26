package com.agusbrunero.routinetracker.navigation

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.agusbrunero.routinetracker.R

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.compose.*
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class NavigationLayoutTest {
    @get:Rule val compose = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun outgoingRoutineFabKeepsItsPositionUntilDestinationLeaves() {
        compose.setContent { RoutineTrackerTheme {
            val nav = rememberNavController()
            NavHost(nav, "list", enterTransition = { fadeIn(tween(300)) }, exitTransition = { fadeOut(tween(300)) }) {
                composable("list") {
                    MainDestinationLayout(RoutineDestinations.ROUTINE_LIST_ROUTE, {}) {
                        Scaffold(floatingActionButton = {
                            FloatingActionButton(onClick = { nav.navigate("editor") }, modifier = Modifier.testTag("new_routine")) { Text("+") }
                        }) { padding -> Box(Modifier.fillMaxSize().padding(padding)) }
                    }
                }
                composable("editor") { Box(Modifier.fillMaxSize().testTag("editor")) }
            }
        } }
        val before = compose.onNodeWithTag("new_routine").getUnclippedBoundsInRoot()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("new_routine").performClick()
        compose.mainClock.advanceTimeBy(100)
        val during = compose.onNodeWithTag("new_routine").getUnclippedBoundsInRoot()
        assertEquals(before, during)
        compose.mainClock.advanceTimeBy(400)
        compose.mainClock.autoAdvance = true
        compose.onNodeWithTag("new_routine").assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.routine_list_title)).assertDoesNotExist()
        compose.onNodeWithTag("editor").assertIsDisplayed()
    }
}
