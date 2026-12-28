package com.agusbrunero.routinetracker

import android.app.Notification
import android.app.NotificationManager
import android.os.SystemClock
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.RoutineCompletion
import com.agusbrunero.routinetracker.core.model.ValueType
import com.agusbrunero.routinetracker.core.notifications.AndroidReminders
import com.agusbrunero.routinetracker.core.notifications.ReminderAccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.TimeZone

/** Exercises actual AlarmManager delivery, the private receiver and notifications on a disposable install. */
class AlarmDeliveryTest {
    private val routines = services.routines()
    private val completions = services.completions()
    private val manager = testApp.getSystemService(NotificationManager::class.java)

    private fun reminders() = manager.activeNotifications.filter {
        it.notification.channelId == AndroidReminders.CHANNEL
    }

    @After fun cleanUp() = runBlocking<Unit> {
        (routines.getAllActiveRoutinesOneShot() + routines.getArchivedRoutines().first())
            .filter { it.title.startsWith(PREFIX) }
            .forEach { routines.deleteRoutine(it.id) }
        services.preferences().setNotificationsEnabled(true)
        services.preferences().setLanguage("en")
        services.reminders().dismissAll()
        services.scheduler().refresh()
    }

    @Test fun blockedAccessKeepsTheTimeWithoutPosting() = runBlocking<Unit> {
        assumeTrue(services.reminders().access() != ReminderAccess.READY)
        val due = LocalDateTime.now().plusSeconds(8).truncatedTo(ChronoUnit.SECONDS)
        val id = routines.upsertRoutine(sample("Blocked", due))
        assertEquals(due.toLocalTime(), routines.getRoutineByIdOneShot(id)?.reminderTime)
        delay(10_000)
        assertTrue(reminders().isEmpty())
    }

    @Test fun pausedRemindersDoNotFire() = runBlocking<Unit> {
        assumeTrue(services.reminders().access() == ReminderAccess.READY)
        val due = LocalDateTime.now().plusSeconds(8).truncatedTo(ChronoUnit.SECONDS)
        val id = routines.upsertRoutine(sample("Paused", due))
        services.preferences().setNotificationsEnabled(false)
        assertTrue(services.scheduler().refresh())
        delay(10_000)
        assertTrue(reminders().isEmpty())
        assertEquals(due.toLocalTime(), routines.getRoutineByIdOneShot(id)?.reminderTime)
    }

    @Test fun recalculationUsesNewLocalTimeZoneWithoutChangingDeviceSettings() = runBlocking<Unit> {
        assumeTrue(services.reminders().access() == ReminderAccess.READY)
        val original = TimeZone.getDefault()
        val offset = java.time.ZonedDateTime.now().offset.totalSeconds
        val newZone = ZoneOffset.ofTotalSeconds(offset + if (offset > 0) -3600 else 3600)
        val localDue = LocalDateTime.now(newZone).plusSeconds(10).truncatedTo(ChronoUnit.SECONDS)
        val id = routines.upsertRoutine(sample("Local time", localDue))
        try {
            // Only the instrumented process sees the change. Use the same refresh as the timezone receiver.
            TimeZone.setDefault(TimeZone.getTimeZone(newZone))
            assertTrue(services.scheduler().refresh())
            awaitOnly(setOf(id))
            assertEquals(localDue.toLocalTime(), routines.getRoutineByIdOneShot(id)?.reminderTime)
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test fun realAlarmFiltersCompletedAndChangedRoutinesThenRearms() = runBlocking<Unit> {
        assumeTrue(services.reminders().access() == ReminderAccess.READY)
        services.preferences().setLanguage("es")
        val due = LocalDateTime.now().plusSeconds(15).truncatedTo(ChronoUnit.SECONDS)
        val next = due.plusSeconds(18)
        val pending = routines.upsertRoutine(sample("Pending", due))
        val numeric = routines.upsertRoutine(sample("Partial", due).copy(valueType = ValueType.NUMERIC, targetValue = 2.5f))
        val completed = routines.upsertRoutine(sample("Done", due))
        completions.upsertCompletion(RoutineCompletion(routineId = completed, date = due.toLocalDate(), isCompleted = true))
        completions.upsertCompletion(RoutineCompletion(
            routineId = numeric, date = due.toLocalDate(), isCompleted = false, numericValue = 1f
        ))
        val moved = routines.upsertRoutine(sample("Moved", due))
        routines.upsertRoutine(sample("Moved", next).copy(id = moved))
        val cleared = routines.upsertRoutine(sample("Cleared", due))
        routines.upsertRoutine(sample("Cleared", due).copy(id = cleared, reminderTime = null))
        routines.archiveRoutine(routines.upsertRoutine(sample("Archived", due)))
        routines.deleteRoutine(routines.upsertRoutine(sample("Deleted", due)))
        val restored = routines.upsertRoutine(sample("Restored", next))
        routines.archiveRoutine(restored)
        routines.upsertRoutine(sample("Restored", next).copy(id = restored))

        assertTrue("Fixtures took too long", LocalDateTime.now() < due)
        assertTrue(reminders().isEmpty())
        awaitOnly(setOf(pending, numeric))
        assertTrue(LocalDateTime.now() >= due)
        val notification = reminders().first { it.tag == pending.toString() }.notification
        assertEquals(PREFIX + "Pending", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(stringsFor("es").getString(R.string.reminder_body), notification.extras.getString(Notification.EXTRA_TEXT))
        assertEquals(Notification.CATEGORY_REMINDER, notification.category)
        assertEquals(Notification.VISIBILITY_PRIVATE, notification.visibility)
        assertTrue(notification.timeoutAfter > 0)
        completions.upsertCompletion(RoutineCompletion(
            routineId = numeric, date = due.toLocalDate(), isCompleted = true, numericValue = 2.5f
        ))
        awaitOnly(setOf(pending))
        services.reminders().dismiss(pending)
        awaitOnly(emptySet())
        awaitOnly(setOf(moved, restored))
        assertTrue(LocalDateTime.now() >= next)
        val followUp = reminders().first().notification
        assertEquals(testApp.packageName, followUp.contentIntent.creatorPackage)
        assertTrue(followUp.contentIntent.isActivity)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        ActivityScenario.launch(MainActivity::class.java).use {
            val monitor = instrumentation.addMonitor(MainActivity::class.java.name, null, false)
            try {
                followUp.contentIntent.send()
                val opened = instrumentation.waitForMonitorWithTimeout(monitor, 5_000)
                assertNotNull("Notification should launch MainActivity", opened)
                if (opened != null) instrumentation.runOnMainSync { opened.finish() }
            } finally {
                instrumentation.removeMonitor(monitor)
            }
        }
    }

    private suspend fun awaitOnly(ids: Set<Long>) {
        val expected = ids.map { it.toString() }.toSet()
        val deadline = SystemClock.elapsedRealtime() + 30_000
        while (reminders().map { it.tag }.toSet() != expected && SystemClock.elapsedRealtime() < deadline) {
            delay(250)
        }
        assertEquals(expected, reminders().map { it.tag }.toSet())
        assertEquals(ids.size, reminders().size)
    }

    private fun sample(title: String, time: LocalDateTime) = Routine(
        title = PREFIX + title, valueType = ValueType.CHECKBOX, recurrenceType = RecurrenceType.ONE_TIME,
        startDate = time.toLocalDate(), reminderTime = time.toLocalTime()
    )

    private companion object {
        const val PREFIX = "Test reminder • "
    }
}
