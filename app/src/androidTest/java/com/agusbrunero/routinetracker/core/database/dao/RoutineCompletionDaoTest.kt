package com.agusbrunero.routinetracker.core.database.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.agusbrunero.routinetracker.core.database.RoutineTrackerDatabase
import com.agusbrunero.routinetracker.core.database.entity.toEntity
import com.agusbrunero.routinetracker.core.model.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate

class RoutineCompletionDaoTest {
    private lateinit var db: RoutineTrackerDatabase
    private val date = LocalDate.of(2026, 9, 10)
    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            RoutineTrackerDatabase::class.java).build()
    }
    @After fun close() { db.close() }

    @Test fun repeatedNaturalKeyWritesPreserveIdAndOriginalDate() = runTest {
        val id = db.routineDao().upsertRoutine(Routine(title = "Read", valueType = ValueType.NUMERIC,
            recurrenceType = RecurrenceType.DAYS_OF_WEEK).toEntity())
        val dao = db.routineCompletionDao()
        val entry = RoutineCompletion(routineId = id, date = date.minusDays(1), isCompleted = false, numericValue = 4f)
        dao.saveCompletion(entry.toEntity())
        val original = dao.getCompletionForRoutineAndDate(id, entry.date)
        dao.saveCompletion(entry.copy(isCompleted = true, numericValue = 10f, isCarriedOver = true).toEntity())
        val rows = dao.getCompletionsForDateRange(date.minusDays(1), date).first()
        assertEquals(1, rows.size)
        assertEquals(original?.id, rows.single().id)
        assertEquals(entry.date, rows.single().date)
        assertTrue(rows.single().isCompleted)
        assertEquals(10f, rows.single().numericValue)
        dao.deleteCompletion(id, entry.date)
        assertTrue(dao.getCompletionsForDate(entry.date).first().isEmpty())
    }
}
