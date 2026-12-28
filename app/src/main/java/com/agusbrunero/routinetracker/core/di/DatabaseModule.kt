package com.agusbrunero.routinetracker.core.di

import android.content.Context
import androidx.room.Room
import com.agusbrunero.routinetracker.core.database.RoutineTrackerDatabase
import com.agusbrunero.routinetracker.core.database.dao.RoutineCompletionDao
import com.agusbrunero.routinetracker.core.database.dao.RoutineDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideRoutineTrackerDatabase(
        @ApplicationContext context: Context
    ): RoutineTrackerDatabase {
        return Room.databaseBuilder(
            context,
            RoutineTrackerDatabase::class.java,
            RoutineTrackerDatabase.DATABASE_NAME
        )
            .addMigrations(RoutineTrackerDatabase.MIGRATION_1_2, RoutineTrackerDatabase.MIGRATION_2_3)
            .build()
    }

    @Provides
    fun provideRoutineDao(database: RoutineTrackerDatabase): RoutineDao {
        return database.routineDao()
    }

    @Provides
    fun provideRoutineCompletionDao(database: RoutineTrackerDatabase): RoutineCompletionDao {
        return database.routineCompletionDao()
    }
}
