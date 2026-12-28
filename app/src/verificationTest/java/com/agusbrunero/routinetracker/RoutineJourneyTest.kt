package com.agusbrunero.routinetracker

import android.view.WindowManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.agusbrunero.routinetracker.core.model.RatingLevel
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.ValueType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class RoutineJourneyTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val english = stringsFor("en")
    private val spanish = stringsFor("es")
    private val routines = services.routines()
    private val completions = services.completions()

    @Before fun prepare() {
        ui.activityRule.scenario.onActivity {
            it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        resetFixtures()
        waitFor(hasText(english.getString(R.string.settings_title)))
    }

    @After fun resetFixtures() = runBlocking<Unit> {
        val all = routines.getAllActiveRoutinesOneShot() + routines.getArchivedRoutines().first()
        all.filter { it.title.startsWith(PREFIX) }.forEach { routines.deleteRoutine(it.id) }
        services.preferences().apply {
            setName("")
            setLanguage("en")
            setUseDarkMode(null)
            setNotificationsEnabled(true)
        }
    }

    private fun waitFor(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        ui.waitUntil(timeoutMillis = 6_000) { ui.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return ui.onNode(matcher)
    }

    private fun text(id: Int) = waitFor(hasText(english.getString(id)))
    private fun icon(id: Int) = waitFor(hasContentDescription(english.getString(id)))
    private fun navigate(id: Int) = waitFor(hasText(english.getString(id)) and hasClickAction()).performClick()

    @Test fun editorSavesClearsAndPreservesRemindersAcrossArchiveRestoreAndDelete() {
        val title = PREFIX + "Morning"
        navigate(R.string.routine_list_title)
        icon(R.string.add_routine_content_description).performClick()
        text(R.string.label_title).performTextReplacement(title)
        icon(R.string.label_select_time).performScrollTo().performClick()
        text(R.string.action_save).performClick()
        waitFor(hasText("08:00")).performScrollTo().assertIsDisplayed()
        icon(R.string.action_save).performClick()
        val options = hasContentDescription(english.getString(R.string.routine_options, title))
        waitFor(options).performClick()
        text(R.string.action_archive).performClick()
        text(R.string.empty_active_routines).assertIsDisplayed()
        text(R.string.tab_archived).performClick()
        waitFor(options).performClick()
        text(R.string.action_edit).performClick()
        val archived = runBlocking { routines.getArchivedRoutines().first().single { it.title == title } }
        assertEquals(LocalTime.of(8, 0), archived.reminderTime)
        icon(R.string.label_clear_time).performScrollTo().performClick()
        text(R.string.label_no_reminder).performScrollTo().assertIsDisplayed()
        icon(R.string.action_save).performClick()
        waitFor(options).performClick()
        val edited = runBlocking { requireNotNull(routines.getRoutineByIdOneShot(archived.id)) }
        assertTrue(edited.isArchived)
        assertEquals(archived.createdAt, edited.createdAt)
        assertNull(edited.reminderTime)
        text(R.string.action_unarchive).performClick()
        text(R.string.empty_archived_routines).assertIsDisplayed()
        text(R.string.tab_active).performClick()
        waitFor(options).performClick()
        text(R.string.action_delete).performClick()
        text(R.string.delete_routine_dialog_title).assertIsDisplayed()
        text(R.string.action_delete).performClick()
        text(R.string.empty_active_routines).assertIsDisplayed()
        assertNull(runBlocking { routines.getRoutineByIdOneShot(edited.id) })
    }

    @Test fun numericGoalRejectsInvalidInputPersistsPartialThenCompleteAndClears() {
        val title = PREFIX + "Water"
        navigate(R.string.routine_list_title)
        icon(R.string.add_routine_content_description).performClick()
        text(R.string.label_title).performTextReplacement(title)
        text(R.string.value_type_numeric).performClick()
        text(R.string.label_target_value).performTextReplacement("-1")
        icon(R.string.action_save).performClick()
        text(R.string.error_target_invalid).performScrollTo().assertIsDisplayed()
        text(R.string.label_target_value).performTextReplacement("2,5")
        icon(R.string.action_save).performClick()
        waitFor(hasText(title))
        val routine = runBlocking { routines.getAllActiveRoutinesOneShot().single { it.title == title } }
        assertEquals(2.5f, routine.targetValue)
        navigate(R.string.agenda_title)
        fun log() = runBlocking { completions.getCompletionForRoutineAndDate(routine.id, LocalDate.now()) }
        fun save(value: String) {
            text(R.string.agenda_log_value).performScrollTo().performClick()
            text(R.string.agenda_value).performTextReplacement(value)
            text(R.string.action_save).performClick()
        }
        save("1")
        text(R.string.agenda_clear).assertExists()
        val partial = requireNotNull(log())
        assertFalse(partial.isCompleted)
        assertEquals(1f, partial.numericValue)
        ui.activityRule.scenario.recreate()
        save("2,5")
        text(R.string.agenda_completed).assertExists()
        val completed = requireNotNull(log())
        assertTrue(completed.isCompleted)
        assertEquals(partial.id, completed.id)
        text(R.string.agenda_clear).performScrollTo().performClick()
        ui.waitUntil(5_000) { log() == null }
    }

    @Test fun carryOverCompletesOnlyOriginalDayAndSurvivesRecreation() {
        val title = PREFIX + "Read"
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val id = runBlocking {
            routines.upsertRoutine(Routine(
                title = title, valueType = ValueType.CHECKBOX, recurrenceType = RecurrenceType.DAYS_OF_WEEK,
                startDate = yesterday, carryOverEnabled = true
            ))
        }
        val carried = hasContentDescription(title) and hasAnySibling(
            hasText(english.getString(R.string.agenda_carried_from, ""), substring = true)
        )
        waitFor(carried).performClick()
        ui.waitUntil(5_000) { ui.onAllNodesWithContentDescription(title).fetchSemanticsNodes().size == 1 }
        ui.onNodeWithContentDescription(title).assertIsOff()
        ui.activityRule.scenario.recreate()
        icon(R.string.agenda_previous_day).performClick()
        text(R.string.agenda_completed).assertExists()
        ui.onNodeWithContentDescription(title).assertIsOn()
        runBlocking {
            assertTrue(completions.getCompletionForRoutineAndDate(id, yesterday)?.isCompleted == true)
            assertNull(completions.getCompletionForRoutineAndDate(id, today))
        }
    }

    @Test fun recurrenceMenuDatePickerAndIntervalKeepAppLanguage() {
        val title = PREFIX + "Plants"
        navigate(R.string.routine_list_title)
        icon(R.string.add_routine_content_description).performClick()
        text(R.string.label_title).performTextReplacement(title)
        text(R.string.recurrence_days_of_week).performScrollTo().performClick()
        text(R.string.recurrence_one_time).performClick()
        icon(R.string.label_start_date).performScrollTo().performClick()
        text(R.string.action_cancel).assertIsDisplayed().performClick()
        text(R.string.recurrence_one_time).performScrollTo().performClick()
        text(R.string.recurrence_every_n_days).performClick()
        text(R.string.label_every_n_days).performScrollTo().performTextReplacement("3")
        icon(R.string.action_save).performClick()
        waitFor(hasText(title))
        val saved = runBlocking { routines.getAllActiveRoutinesOneShot().single { it.title == title } }
        assertEquals(RecurrenceType.EVERY_N_DAYS, saved.recurrenceType)
        assertEquals(3, saved.recurrenceInterval)
    }

    @Test fun ratingCanBeChangedAndClearedOnTheSameEntry() {
        val id = runBlocking {
            routines.upsertRoutine(Routine(
                title = PREFIX + "Mood", valueType = ValueType.RATING, recurrenceType = RecurrenceType.DAYS_OF_WEEK
            ))
        }
        fun log() = runBlocking { completions.getCompletionForRoutineAndDate(id, LocalDate.now()) }
        text(R.string.rating_good).performScrollTo().performClick()
        text(R.string.agenda_completed).assertExists()
        val original = requireNotNull(log())
        assertTrue(original.isCompleted)
        text(R.string.rating_great).performScrollTo().performClick()
        ui.waitUntil(5_000) { log()?.ratingValue == RatingLevel.GREAT }
        assertEquals(original.id, log()?.id)
        text(R.string.agenda_clear).performScrollTo().performClick()
        ui.waitUntil(5_000) { log() == null }
    }

    @Test fun settingsPersistLanguageThemeAndPauseAcrossRecreation() {
        navigate(R.string.settings_title)
        text(R.string.settings_name).performTextReplacement("Ana")
        icon(R.string.action_save).performClick()
        ui.waitUntil(5_000) { runBlocking { services.preferences().userPreferencesFlow.first().name == "Ana" } }
        text(R.string.theme_dark).performScrollTo().performClick()
        ui.waitUntil(5_000) { runBlocking { services.preferences().userPreferencesFlow.first().useDarkMode } }
        text(R.string.reminder_channel).performScrollTo().assertIsOn().performClick()
        ui.waitUntil(5_000) { runBlocking { !services.preferences().userPreferencesFlow.first().notificationsEnabled } }
        text(R.string.language_spanish).performScrollTo().performClick()
        waitFor(hasText(spanish.getString(R.string.settings_language)))
        ui.activityRule.scenario.recreate()
        waitFor(hasText("Ana")).assertExists()
        waitFor(hasText(spanish.getString(R.string.theme_dark))).performScrollTo().assertIsSelected()
        waitFor(hasText(spanish.getString(R.string.reminder_channel))).performScrollTo().assertIsOff().performClick()
        ui.waitUntil(5_000) { runBlocking { services.preferences().userPreferencesFlow.first().notificationsEnabled } }
        waitFor(hasText(spanish.getString(R.string.theme_light))).performScrollTo().performClick()
        ui.waitUntil(5_000) { runBlocking { !services.preferences().userPreferencesFlow.first().useDarkMode } }
        waitFor(hasText(spanish.getString(R.string.theme_automatic))).performScrollTo().performClick()
        ui.waitUntil(5_000) { runBlocking { !services.preferences().userPreferencesFlow.first().hasThemePreference } }
    }

    private companion object {
        const val PREFIX = "Test • "
    }
}
