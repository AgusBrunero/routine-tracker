package com.agusbrunero.routinetracker.core.database.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.agusbrunero.routinetracker.core.database.RoutineTrackerDatabase
import com.agusbrunero.routinetracker.core.database.entity.RoutineEntity
import com.agusbrunero.routinetracker.core.database.entity.toEntity
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.RoutineBanner
import com.agusbrunero.routinetracker.core.model.RoutineIcon
import com.agusbrunero.routinetracker.core.model.ValueType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
class RoutineDaoTest {

    private lateinit var database: RoutineTrackerDatabase
    private lateinit var routineDao: RoutineDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            RoutineTrackerDatabase::class.java
        ).allowMainThreadQueries().build()
        routineDao = database.routineDao()
    }

    @After
    fun closeDb() {
        database.close()
    }

    @Test
    fun photoFollowsItsOwnerAndIsRemovedOnReplacementOrDeletion() = runTest {
        val entry = Routine(
            title = "Ride", valueType = ValueType.CHECKBOX, recurrenceType = RecurrenceType.ONE_TIME,
            banner = RoutineBanner.PHOTO, icon = RoutineIcon.BIKE
        ).toEntity()
        val bytes = byteArrayOf(1, 2, 3)
        val id = routineDao.saveRoutine(entry, bytes)
        val saved = entry.copy(id = id)
        assertEquals(saved, routineDao.getRoutineByIdOneShot(id))
        routineDao.archiveRoutine(id)
        routineDao.saveRoutine(saved, null)
        assertArrayEquals(bytes, routineDao.getBannerPhoto(id))
        routineDao.saveRoutine(saved.copy(banner = RoutineBanner.PARK_RIDE), null)
        assertNull(routineDao.getBannerPhoto(id))
        routineDao.saveRoutine(saved, bytes)
        routineDao.deleteRoutine(id)
        assertNull(routineDao.getBannerPhoto(id))
    }

    @Test
    fun insertAndReadRoutine() = runTest {
        val entity = RoutineEntity(
            title = "Morning Meditation",
            description = "10 minutes mindfulness",
            valueType = ValueType.CHECKBOX,
            targetValue = null,
            unit = null,
            recurrenceType = RecurrenceType.DAYS_OF_WEEK,
            daysOfWeekBitmask = 127,
            recurrenceInterval = 1,
            dayOfMonth = null,
            dayOfYear = null,
            startDate = LocalDate.of(2026, 1, 1),
            endDate = null,
            carryOverEnabled = true,
            reminderTime = null
        )

        val id = routineDao.upsertRoutine(entity)
        val loaded = routineDao.getRoutineById(id).first()

        assertNotNull(loaded)
        assertEquals("Morning Meditation", loaded?.title)
        assertEquals(ValueType.CHECKBOX, loaded?.valueType)
        assertEquals(emptyList<Long>(), routineDao.getActiveReminders().map { it.id })
        routineDao.upsertRoutine(entity.copy(id = id, reminderTime = LocalTime.NOON))
        assertEquals(listOf(id), routineDao.getActiveReminders().map { it.id })
        routineDao.archiveRoutine(id)
        assertEquals(emptyList<Long>(), routineDao.getActiveReminders().map { it.id })
    }
}
