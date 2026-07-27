package com.agusbrunero.routinetracker.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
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
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class RoutineTrackerDatabase : RoomDatabase() {
    abstract fun routineDao(): RoutineDao
    abstract fun routineCompletionDao(): RoutineCompletionDao

    companion object {
        const val DATABASE_NAME = "routine_tracker.db"
    }
}
