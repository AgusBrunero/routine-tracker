package com.agusbrunero.routinetracker.features.agenda

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.agusbrunero.routinetracker.R

import androidx.compose.ui.test.*
import androidx.compose.runtime.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.agusbrunero.routinetracker.core.model.*
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class AgendaScreenTest {
    @get:Rule val compose = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val date = LocalDate.of(2026, 9, 10)
    private fun item(type: ValueType) = AgendaItem(Routine(id = 1, title = "Read",
        valueType = type, recurrenceType = RecurrenceType.DAYS_OF_WEEK), null, date)

    @Test fun checkboxEmitsIntentAndDateControlsWork() {
        var checked = false
        var selected = date
        compose.setContent { RoutineTrackerTheme {
            AgendaContent(AgendaUiState(date, listOf(item(ValueType.CHECKBOX)), false),
                { selected = it }, {}, { _, value -> checked = value }, {}, { _, _ -> }, {}, {}, {})
        } }
        compose.onNodeWithContentDescription("Read").performClick()
        compose.runOnIdle { assertTrue(checked) }
        // Stateless content keeps the Room-provided state until a new state is delivered.
        compose.onNodeWithContentDescription("Read").assertIsOff()
        compose.onNodeWithContentDescription(context.getString(R.string.agenda_next_day)).performClick()
        compose.runOnIdle { assertEquals(date.plusDays(1), selected) }
    }

    @Test fun numericOpensEntryAndRatingEmitsSelection() {
        var opened = false
        var selected: RatingLevel? = null
        compose.setContent { RoutineTrackerTheme {
            AgendaContent(AgendaUiState(date, listOf(item(ValueType.NUMERIC), item(ValueType.RATING)
                .copy(routine = item(ValueType.RATING).routine.copy(id = 2))), false),
                {}, {}, { _, _ -> }, { opened = true }, { _, rating -> selected = rating }, {}, {}, {})
        } }
        compose.onNodeWithText(context.getString(R.string.agenda_log_value)).performScrollTo().performClick()
        compose.runOnIdle { assertTrue(opened) }
        compose.onNodeWithText(context.getString(R.string.rating_good)).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(RatingLevel.GOOD, selected) }
    }

    @Test fun todayFabOnlyAppearsAwayFromTodayAndReturnsToToday() {
        val today = LocalDate.now()
        compose.setContent {
            var selected by remember { mutableStateOf(today) }
            RoutineTrackerTheme {
                AgendaContent(AgendaUiState(selected, isLoading = false), { selected = it }, {},
                    { _, _ -> }, {}, { _, _ -> }, {}, {}, {})
            }
        }
        compose.onNodeWithText(context.getString(R.string.agenda_today)).assertDoesNotExist()
        compose.onNodeWithContentDescription(context.getString(R.string.agenda_previous_day)).performClick()
        compose.onNodeWithText(context.getString(R.string.agenda_today)).assertIsDisplayed().performClick()
        compose.onNodeWithText(context.getString(R.string.agenda_today)).assertDoesNotExist()
        compose.onNodeWithContentDescription(context.getString(R.string.agenda_next_day)).performClick()
        compose.onNodeWithText(context.getString(R.string.agenda_today)).assertIsDisplayed().performClick()
        compose.onNodeWithText(context.getString(R.string.agenda_today)).assertDoesNotExist()
    }

    @Test fun completedTasksAreBelowPendingAndCanBeHiddenAndShown() {
        val pending = item(ValueType.CHECKBOX).copy(routine = item(ValueType.CHECKBOX).routine.copy(title = "Pending task"))
        val completed = pending.copy(routine = pending.routine.copy(id = 2, title = "Finished task"),
            completion = RoutineCompletion(routineId = 2, date = date, isCompleted = true))
        compose.setContent {
            var expanded by remember { mutableStateOf(true) }
            RoutineTrackerTheme {
                AgendaContent(AgendaUiState(date, listOf(completed, pending), false), {}, {},
                    { _, _ -> }, {}, { _, _ -> }, {}, {}, {}, completedExpanded = expanded,
                    onToggleCompleted = { expanded = !expanded })
            }
        }
        compose.onNodeWithText("Pending").assertDoesNotExist()
        compose.onNodeWithText("Pending task").assertIsDisplayed()
        compose.onNodeWithText("Finished task").assertIsDisplayed()
        val pendingBounds = compose.onNodeWithText("Pending task").fetchSemanticsNode().boundsInRoot
        val completedBounds = compose.onNodeWithText("Finished task").fetchSemanticsNode().boundsInRoot
        assertTrue(pendingBounds.top < completedBounds.top)
        compose.onNodeWithText(context.getString(R.string.agenda_completed)).performTouchInput { click(centerLeft + androidx.compose.ui.geometry.Offset(10f, 0f)) }
        compose.onNodeWithText("Finished task").assertDoesNotExist()
        compose.onNodeWithText("Pending task").assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.agenda_completed)).performTouchInput { click(center) }
        compose.onNodeWithText("Finished task").assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.agenda_completed)).performTouchInput {
            click(centerRight - androidx.compose.ui.geometry.Offset(10f, 0f))
        }
        compose.onNodeWithText("Finished task").assertDoesNotExist()
    }
    @Test fun swipesNavigateDaysWhileVerticalAndShortDragsDoNot() {
        var selected = date
        compose.setContent {
            var current by remember { mutableStateOf(date) }
            RoutineTrackerTheme {
                AgendaContent(AgendaUiState(current, isLoading = false), { current = it; selected = it }, {},
                    { _, _ -> }, {}, { _, _ -> }, {}, {}, {})
            }
        }
        compose.onNodeWithTag("agenda_content").performTouchInput { swipeLeft() }
        compose.runOnIdle { assertEquals(date.plusDays(1), selected) }
        compose.onNodeWithTag("agenda_content").performTouchInput { swipeRight() }
        compose.runOnIdle { assertEquals(date, selected) }
        compose.onNodeWithTag("agenda_content").performTouchInput { swipeUp() }
        compose.runOnIdle { assertEquals(date, selected) }
        compose.onNodeWithTag("agenda_content").performTouchInput {
            swipe(center, center.copy(x = center.x - 10f))
        }
        compose.runOnIdle { assertEquals(date, selected) }
    }
    @Test fun agendaContentFollowsTheFingerBeforeTheSelectedDayChanges() {
        var selected = date
        compose.setContent { RoutineTrackerTheme {
            AgendaContent(AgendaUiState(date, isLoading = false), { selected = it }, {},
                { _, _ -> }, {}, { _, _ -> }, {}, {}, {})
        } }
        val dateLabel = date.format(java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM))
        val before = compose.onNodeWithText(dateLabel).getUnclippedBoundsInRoot()
        compose.onNodeWithTag("agenda_content").performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(-width * 0.2f, 0f), delayMillis = 200)
        }
        val during = compose.onNodeWithText(dateLabel).getUnclippedBoundsInRoot()
        assertTrue(during.left < before.left)
        compose.runOnIdle { assertEquals(date, selected) }
        compose.onNodeWithTag("agenda_content").performTouchInput { cancel() }
    }
    @Test fun emptyAgendaShowsMessage() {
        compose.setContent { RoutineTrackerTheme {
            AgendaContent(AgendaUiState(date, isLoading = false), {}, {}, { _, _ -> }, {}, { _, _ -> }, {}, {}, {})
        } }
        compose.onNodeWithText(context.getString(R.string.agenda_empty)).assertIsDisplayed()
    }
}
