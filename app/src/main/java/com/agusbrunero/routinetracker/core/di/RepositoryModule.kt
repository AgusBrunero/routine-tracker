package com.agusbrunero.routinetracker.core.di

import com.agusbrunero.routinetracker.core.repository.RoutineCompletionRepository
import com.agusbrunero.routinetracker.core.repository.RoutineCompletionRepositoryImpl
import com.agusbrunero.routinetracker.core.repository.RoutineRepository
import com.agusbrunero.routinetracker.core.repository.RoutineRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindRoutineRepository(
        impl: RoutineRepositoryImpl
    ): RoutineRepository

    @Binds
    @Singleton
    abstract fun bindRoutineCompletionRepository(
        impl: RoutineCompletionRepositoryImpl
    ): RoutineCompletionRepository
}
