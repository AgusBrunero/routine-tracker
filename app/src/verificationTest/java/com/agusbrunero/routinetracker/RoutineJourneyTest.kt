package com.agusbrunero.routinetracker

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import android.view.WindowManager
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.agusbrunero.routinetracker.core.model.RatingLevel
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.RoutineBanner
import com.agusbrunero.routinetracker.core.model.RoutineIcon
import com.agusbrunero.routinetracker.core.model.ValueType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File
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

    private fun assertIconCenteredOnBannerEdge() {
        val banner = icon(R.string.appearance_banner).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val circle = icon(R.string.appearance_icon).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertEquals(banner.center.x, circle.center.x, 1f)
        assertEquals(banner.bottom, circle.center.y, 1f)
    }

    @Test fun searchSwipeChooseSaveReopenAndClearAppearance() {
        val title = PREFIX + "Ride"
        navigate(R.string.routine_list_title)
        icon(R.string.add_routine_content_description).performClick()
        assertIconCenteredOnBannerEdge()
        text(R.string.label_title).performTextReplacement(title)
        icon(R.string.appearance_banner).performScrollTo().performClick()
        text(R.string.color_blue).assertIsSelected()
        text(R.string.color_sky).performClick()
        icon(R.string.appearance_banner).performClick()
        text(R.string.color_sky).assertIsSelected()
        ui.onRoot().performTouchInput { swipeLeft() }
        text(R.string.appearance_art).assertIsSelected()
        ui.onNode(hasSetTextAction()).performTextReplacement("xyz")
        text(R.string.appearance_empty).assertIsDisplayed()
        ui.onNode(hasSetTextAction()).performTextReplacement("plaza")
        text(R.string.appearance_park).performClick()
        icon(R.string.appearance_icon).performClick()
        ui.onNode(hasSetTextAction()).performTextReplacement("bici")
        ui.onNodeWithText(english.getString(R.string.icon_music)).assertDoesNotExist()
        text(R.string.icon_bike).performClick()
        assertIconCenteredOnBannerEdge()
        icon(R.string.action_save).performClick()
        val options = hasContentDescription(english.getString(R.string.routine_options, title))
        waitFor(options).performClick()
        val saved = runBlocking { routines.getAllActiveRoutinesOneShot().single { it.title == title } }
        assertEquals(RoutineBanner.PARK_RIDE, saved.banner)
        assertEquals(RoutineIcon.BIKE, saved.icon)
        text(R.string.action_edit).performClick()
        icon(R.string.appearance_banner).performClick()
        text(R.string.appearance_park).assertIsSelected()
        ui.onRoot().performTouchInput { swipeRight() }
        text(R.string.color_blue).performClick()
        icon(R.string.appearance_icon).performClick()
        text(R.string.appearance_remove_icon).performClick()
        icon(R.string.action_save).performClick()
        waitFor(options)
        val cleared = runBlocking { requireNotNull(routines.getRoutineByIdOneShot(saved.id)) }
        assertEquals(RoutineBanner.BLUE, cleared.banner)
        assertNull(cleared.icon)
    }

    @Test fun galleryUsesOnlyPickedImageAndKeepsLocalCopy() {
        val title = PREFIX + "Photo"
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val file = File(testApp.cacheDir, "garden.png")
        val bitmap = android.graphics.Bitmap.createBitmap(640, 960, android.graphics.Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.GREEN)
        android.graphics.Canvas(bitmap).drawRect(
            0f, 0f, 640f, 320f, android.graphics.Paint().apply { color = android.graphics.Color.RED }
        )
        file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        // Intercept the picker intent so no personal photos are opened during automation.
        val monitor = object : Instrumentation.ActivityMonitor() {
            override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
                if (intent.type != "image/*") return null
                return Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(Uri.fromFile(file)))
            }
        }
        instrumentation.addMonitor(monitor)
        try {
            navigate(R.string.routine_list_title)
            icon(R.string.add_routine_content_description).performClick()
            text(R.string.label_title).performTextReplacement(title)
            icon(R.string.appearance_banner).performScrollTo().performClick()
            text(R.string.appearance_gallery).performClick()
            text(R.string.appearance_pick).performClick()
            val initial = english.getString(R.string.crop_percent, 100)
            fun zoom() = icon(R.string.crop_frame).fetchSemanticsNode().config[SemanticsProperties.StateDescription]
            fun zoomIn() = icon(R.string.crop_frame).performTouchInput {
                pinch(
                    start0 = center.copy(x = width * 0.4f), end0 = center.copy(x = width * 0.2f),
                    start1 = center.copy(x = width * 0.6f), end1 = center.copy(x = width * 0.8f)
                )
            }
            icon(R.string.crop_apply).assertIsDisplayed()
            ui.onNodeWithText(english.getString(R.string.crop_apply)).assertDoesNotExist()
            ui.onNode(SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.SetProgress))
                .assertDoesNotExist()
            assertEquals(initial, zoom())
            zoomIn()
            assertNotEquals(initial, zoom())
            icon(R.string.crop_frame).performTouchInput { doubleClick() }
            assertEquals(initial, zoom())
            zoomIn()
            val appliedZoom = zoom()
            assertNotEquals(initial, appliedZoom)
            icon(R.string.crop_frame).performTouchInput { swipeDown() }
            ui.activityRule.scenario.recreate()
            assertEquals(appliedZoom, zoom())
            val frame = icon(R.string.crop_frame).captureToImage().toPixelMap()
            val preview = frame[frame.width / 2, frame.height / 2]
            assertTrue(preview.red > 0.9f && preview.green < 0.1f)
            icon(R.string.crop_apply).performClick()
            assertIconCenteredOnBannerEdge()
            waitFor(hasContentDescription(english.getString(R.string.action_save)) and isEnabled()).performClick()
            val options = hasContentDescription(english.getString(R.string.routine_options, title))
            waitFor(options)
            val routine = runBlocking { routines.getAllActiveRoutinesOneShot().single { it.title == title } }
            assertEquals(RoutineBanner.PHOTO, routine.banner)
            val jpeg = runBlocking { requireNotNull(routines.getBannerPhoto(routine.id)) }
            val crop = android.graphics.BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)
            assertTrue(crop.width in 1 until bitmap.width)
            assertTrue(kotlin.math.abs(crop.width - 3 * crop.height) <= 1)
            val middle = crop.getPixel(crop.width / 2, crop.height / 2)
            assertTrue(android.graphics.Color.red(middle) > 240)
            assertTrue(android.graphics.Color.green(middle) < 15)
            waitFor(options).performClick()
            text(R.string.action_edit).performClick()
            icon(R.string.appearance_banner).performClick()
            text(R.string.appearance_photo).assertIsSelected()
            text(R.string.appearance_pick).performClick()
            icon(R.string.crop_frame).assertIsDisplayed()
            icon(R.string.action_cancel).performClick()
            file.delete()
            icon(R.string.action_save).performClick()
            waitFor(options).performClick()
            assertArrayEquals(jpeg, runBlocking { routines.getBannerPhoto(routine.id) })
            text(R.string.action_edit).performClick()
            icon(R.string.appearance_banner).performClick()
            text(R.string.appearance_photo).assertIsSelected()
            text(R.string.appearance_color).performClick()
            text(R.string.color_green).performClick()
            icon(R.string.action_save).performClick()
            waitFor(options)
            assertNull(runBlocking { routines.getBannerPhoto(routine.id) })
        } finally {
            instrumentation.removeMonitor(monitor)
            file.delete()
        }
    }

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

    @Test fun monthlyAndYearlySelectionsRespectMonthLengthsAndPersist() {
        val title = PREFIX + "Anniversary"
        val months = english.resources.getStringArray(R.array.month_names)
        fun day(number: Int) = ui.onNodeWithText(number.toString())
        fun month(number: Int) = waitFor(hasText(months[number - 1]))
        navigate(R.string.routine_list_title)
        icon(R.string.add_routine_content_description).performClick()
        text(R.string.label_title).performTextReplacement(title)
        text(R.string.recurrence_days_of_week).performScrollTo().performClick()
        text(R.string.recurrence_monthly).performClick()
        day(28).performScrollTo().performClick()
        ui.onNodeWithText(english.getString(R.string.monthly_short_hint)).assertDoesNotExist()
        for (n in 29..31) {
            day(n).performScrollTo().performClick().assertIsSelected()
            text(R.string.monthly_short_hint).performScrollTo().assertIsDisplayed()
        }
        text(R.string.recurrence_monthly).performScrollTo().performClick()
        text(R.string.recurrence_yearly).performClick()
        day(31).performScrollTo().performClick()
        month(1).performScrollTo().performClick()
        month(4).performClick()
        day(31).assertDoesNotExist()
        day(30).assertIsSelected()
        month(4).performScrollTo().performClick()
        month(2).performClick()
        day(30).assertDoesNotExist()
        day(29).performScrollTo().assertIsSelected()
        text(R.string.yearly_february_hint).performScrollTo().assertIsDisplayed()
        day(28).performClick()
        ui.onNodeWithText(english.getString(R.string.yearly_february_hint)).assertDoesNotExist()
        day(29).performClick()
        icon(R.string.action_save).performClick()
        val options = hasContentDescription(english.getString(R.string.routine_options, title))
        waitFor(options).performClick()
        val saved = runBlocking { routines.getAllActiveRoutinesOneShot().single { it.title == title } }
        assertEquals(java.time.MonthDay.of(2, 29), saved.dayOfYear)
        text(R.string.action_edit).performClick()
        month(2).performScrollTo().assertIsDisplayed()
        day(29).performScrollTo().assertIsSelected()
        day(30).assertDoesNotExist()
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
