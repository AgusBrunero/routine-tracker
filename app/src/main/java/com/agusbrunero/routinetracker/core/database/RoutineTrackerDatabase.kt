package com.agusbrunero.routinetracker.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.agusbrunero.routinetracker.core.database.converter.Converters
import com.agusbrunero.routinetracker.core.database.dao.RoutineCompletionDao
import com.agusbrunero.routinetracker.core.database.dao.RoutineDao
import com.agusbrunero.routinetracker.core.database.entity.RoutineCompletionEntity
import com.agusbrunero.routinetracker.core.database.entity.RoutineEntity

@Database(
    entities = [
        RoutineEntity::class,
        RoutineCompletionEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class RoutineTrackerDatabase : RoomDatabase() {
    abstract fun routineDao(): RoutineDao
    abstract fun routineCompletionDao(): RoutineCompletionDao

    companion object {
        const val DATABASE_NAME = "routine_tracker.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE routines ADD COLUMN day_of_year TEXT")
            }
        }
    }
}
