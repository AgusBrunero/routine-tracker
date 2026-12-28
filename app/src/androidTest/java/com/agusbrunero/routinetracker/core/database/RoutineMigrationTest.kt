package com.agusbrunero.routinetracker.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RoutineMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        RoutineTrackerDatabase::class.java
    )

    @Test
    fun versionTwoRoutinesReceiveDefaultAppearance() {
        val name = "migration-2-3.db"
        helper.createDatabase(name, 2).use { db ->
            db.execSQL(
                """INSERT INTO routines (id, title, value_type, recurrence_type, days_of_week_bitmask,
                   recurrence_interval, start_date, day_of_year, carry_over_enabled, is_archived, created_at)
                   VALUES (4, 'Ride', 'CHECKBOX', 'YEARLY', 127, 1, '2024-02-29', '--02-29', 0, 1, 123)"""
            )
        }
        helper.runMigrationsAndValidate(name, 3, true, RoutineTrackerDatabase.MIGRATION_2_3).use { db ->
            db.query("SELECT banner, icon, day_of_year FROM routines WHERE id = 4 AND is_archived = 1").use {
                assertTrue(it.moveToFirst())
                assertEquals("BLUE", it.getString(0))
                assertTrue(it.isNull(1))
                assertEquals("--02-29", it.getString(2))
            }
        }
    }

    @Test
    fun migrationPreservesRoutineAndCompletion() {
        val name = "migration-1-2.db"
        helper.createDatabase(name, 1).use { db ->
            db.execSQL(
                """INSERT INTO routines (id, title, value_type, recurrence_type, days_of_week_bitmask,
                   recurrence_interval, start_date, carry_over_enabled, reminder_time, is_archived, created_at)
                   VALUES (7, 'Run', 'CHECKBOX', 'YEARLY', 127, 1, '2026-01-01', 0, '08:30', 0, 123)"""
            )
            db.execSQL(
                """INSERT INTO routine_completions (routine_id, date, is_completed, is_carried_over)
                   VALUES (7, '2026-01-01', 1, 0)"""
            )
        }
        helper.runMigrationsAndValidate(name, 2, true, RoutineTrackerDatabase.MIGRATION_1_2).use { db ->
            db.query(
                """SELECT title, reminder_time, day_of_year, is_completed FROM routines
                   JOIN routine_completions ON routine_id = routines.id WHERE routines.id = 7"""
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Run", cursor.getString(0))
                assertEquals("08:30", cursor.getString(1))
                assertTrue(cursor.isNull(2))
                assertEquals(1, cursor.getInt(3))
            }
        }
    }
}
